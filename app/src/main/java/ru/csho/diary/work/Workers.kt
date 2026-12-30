package ru.csho.diary.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.flow.first
import ru.csho.diary.CshoApp
import ru.csho.diary.core.AppConfig
import ru.csho.diary.core.DateTools
import ru.csho.diary.core.FormatTools
import ru.csho.diary.core.Notifications
import ru.csho.diary.data.local.toDomain
import ru.csho.diary.domain.QuarterResults
import ru.csho.diary.domain.model.HomeworkStatus
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Окно, в котором оценка считается свежей для уведомления. */
private const val GRADE_NOTIFY_WINDOW_DAYS = 7L

private val networkConstraint = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)
    .build()

object WorkScheduler {
    const val GRADES_NOW_WORK = "csho-grades-now"
    const val KEY_MANUAL = "manual"
    const val KEY_RESULT_MESSAGE = "result_message"
    const val KEY_CHECKED = "checked"
    const val KEY_NEW_COUNT = "new_count"

    fun scheduleAll(context: Context) {
        val manager = WorkManager.getInstance(context)
        scheduleGrades(context)

        val homework = PeriodicWorkRequestBuilder<HomeworkWorker>(6, TimeUnit.HOURS)
            .setConstraints(networkConstraint)
            .build()
        manager.enqueueUniquePeriodicWork(AppConfig.WORK_HOMEWORK, ExistingPeriodicWorkPolicy.UPDATE, homework)

        val schedule = PeriodicWorkRequestBuilder<ScheduleWorker>(12, TimeUnit.HOURS)
            .setConstraints(networkConstraint)
            .build()
        manager.enqueueUniquePeriodicWork(AppConfig.WORK_SCHEDULE, ExistingPeriodicWorkPolicy.UPDATE, schedule)

        val results = PeriodicWorkRequestBuilder<QuarterResultsWorker>(12, TimeUnit.HOURS)
            .build()
        manager.enqueueUniquePeriodicWork(AppConfig.WORK_RESULTS, ExistingPeriodicWorkPolicy.UPDATE, results)
        // Сразу проверяем итоги четверти при запуске: если окно уже открыто,
        // уведомление придёт без ожидания периодического воркера.
        manager.enqueueUniqueWork(
            "${AppConfig.WORK_RESULTS}-now",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<QuarterResultsWorker>().build(),
        )

        val backup = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS)
            .build()
        manager.enqueueUniquePeriodicWork(AppConfig.WORK_BACKUP, ExistingPeriodicWorkPolicy.KEEP, backup)
    }

    /**
     * Пересоздаёт периодическую задачу проверки оценок с актуальными
     * ограничениями. Политика UPDATE заменяет старые зависшие задачи,
     * созданные прежними версиями с KEEP, и применяет новый интервал.
     */
    fun scheduleGrades(context: Context) {
        val grades = PeriodicWorkRequestBuilder<GradesWorker>(15, TimeUnit.MINUTES)
            .setConstraints(networkConstraint)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            AppConfig.WORK_GRADES,
            ExistingPeriodicWorkPolicy.UPDATE,
            grades,
        )
    }

    /** Запускает разовую проверку оценок и возвращает id задачи. */
    fun runGradesNow(context: Context): UUID {
        val request = OneTimeWorkRequestBuilder<GradesWorker>()
            .setConstraints(networkConstraint)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .setInputData(workDataOf(KEY_MANUAL to true))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            GRADES_NOW_WORK,
            ExistingWorkPolicy.REPLACE,
            request,
        )
        return request.id
    }

    /** Останавливает все фоновые задачи (полный сброс данных). */
    fun cancelAll(context: Context) {
        runCatching { WorkManager.getInstance(context).cancelAllWork() }
    }

    fun runBackupNow(context: Context) {
        WorkManager.getInstance(context).enqueue(
            androidx.work.OneTimeWorkRequestBuilder<BackupWorker>().build(),
        )
    }
}

class GradesWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val manual = inputData.getBoolean(WorkScheduler.KEY_MANUAL, false)
        fun finish(message: String = "", checked: Int = 0, newCount: Int = 0): Result =
            if (manual) {
                Result.success(
                    workDataOf(
                        WorkScheduler.KEY_RESULT_MESSAGE to message,
                        WorkScheduler.KEY_CHECKED to checked,
                        WorkScheduler.KEY_NEW_COUNT to newCount,
                    ),
                )
            } else {
                Result.success()
            }

        val graph = CshoApp.graph ?: return finish("Приложение ещё не готово")
        val account = graph.auth.currentBlocking() ?: return finish("Нет активного профиля")
        // Оценки сравниваем строго по GUID профиля, для которого запущен
        // воркер: активный аккаунт может смениться посреди синхронизации.
        val guid = account.guid
        if (!graph.network.isCurrentlyOnline()) return Result.retry()
        val settings = graph.settings.current()
        if (!settings.notificationsEnabled && !manual) return Result.success()
        if (!manual) {
            // Тихий ночной режим 22:30–07:30 и пропуск воскресенья.
            val nowDateTime = java.time.LocalDateTime.now()
            if (nowDateTime.dayOfWeek == java.time.DayOfWeek.SUNDAY) return Result.success()
            val now = nowDateTime.toLocalTime()
            val minutes = now.hour * 60 + now.minute
            if (minutes >= 22 * 60 + 30 || minutes < 7 * 60 + 30) return Result.success()
            if (now.hour < settings.gradeNotifyHour ||
                (now.hour == settings.gradeNotifyHour && now.minute < settings.gradeNotifyMinute)
            ) {
                return Result.success()
            }
        }
        // Сессия Госуслуг могла истечь за время простоя. Обновляем её
        // заранее, иначе marksbyperiod вернёт ошибку авторизации и фоновая
        // проверка тихо завершится без уведомления.
        runCatching { graph.auth.refreshSessionIfStale() }
        val beforeById = graph.diary.gradesSnapshot(guid).associateBy { it.id }
        val result = graph.diary.syncEverything()
        if (!result.success) {
            val networkError = !graph.network.isCurrentlyOnline() ||
                result.message.contains("Сервер недоступен", ignoreCase = true) ||
                result.message.contains("интернет", ignoreCase = true) ||
                graph.diary.serverOverloaded.value
            if (networkError) return Result.retry()
            return finish("Не удалось проверить оценки: ${result.message.ifBlank { "ошибка синхронизации" }}")
        }
        // Пользователь переключился на другого ребёнка/демо, пока шла
        // синхронизация: оценки одного профиля нельзя выдавать за новый
        // список другого.
        if (graph.auth.currentBlocking()?.guid != guid) {
            return finish("Профиль сменился во время проверки")
        }
        val recentFrom = LocalDate.now().minusDays(GRADE_NOTIFY_WINDOW_DAYS)
        val after = graph.diary.gradesSnapshot(guid)
        val newMarks = after.filter { grade ->
            // Убранные и уже просмотренные оценки не уведомляют.
            if (grade.isDeleted || !grade.isNew) return@filter false
            val gradeDate = DateTools.parseDate(grade.date)
            if (gradeDate != null && gradeDate.isBefore(recentFrom)) return@filter false
            val old = beforeById[grade.id]
            when {
                old == null -> true
                old.isDeleted != grade.isDeleted -> true
                old.value != grade.value -> true
                !old.isNew && grade.isNew -> true
                else -> false
            }
        }
        // Android 13+ требует явное разрешение POST_NOTIFICATIONS.
        val canPost = Notifications.canPost(applicationContext)
        if (newMarks.isNotEmpty() && settings.notificationsEnabled) {
            graph.settings.markGradesNotified(guid, newMarks.last().id)
            if (canPost) {
                // Канал создаём/обновляем перед отправкой: гарантированно HIGH.
                Notifications.createChannels(applicationContext)
                // Время жизни — из настроек; уникальный id у каждой оценки, чтобы
                // несколько новых отметок не перезаписывали друг друга.
                Notifications.notifyGrades(applicationContext, newMarks, settings.gradeNotificationTimeoutSec)
            }
        }
        val checked = after.size
        val message = when {
            newMarks.isNotEmpty() && settings.notificationsEnabled && canPost ->
                "Проверено оценок: $checked. Новых: ${newMarks.size}"
            newMarks.isNotEmpty() && settings.notificationsEnabled && !canPost ->
                "Проверено оценок: $checked. Новых: ${newMarks.size}. Нет разрешения на уведомления"
            newMarks.isNotEmpty() ->
                "Проверено оценок: $checked. Новых: ${newMarks.size}. Уведомления выключены"
            else -> "Проверено оценок: $checked. Новых нет"
        }
        return finish(message, checked, newMarks.size)
    }
}

/**
 * Уведомление «Итоги четверти готовы» в конце четверти (около 30-го числа).
 * Приходит один раз за период на аккаунт.
 */
class QuarterResultsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val graph = CshoApp.graph ?: return Result.success()
        val account = graph.auth.currentBlocking() ?: return Result.success()
        val settings = graph.settings.current()
        val periods = graph.db.periodDao().observeAll(account.guid).first().map { it.toDomain() }
        val info = QuarterResults.current(periods, DateTools.today()) ?: return Result.success()
        if (graph.settings.resultsNotified(account.guid, info.period.sysGuid)) return Result.success()
        if (!settings.notificationsEnabled) return Result.success()
        Notifications.quarterResults(applicationContext, info)
        graph.settings.markResultsNotified(account.guid, info.period.sysGuid)
        return Result.success()
    }
}

class HomeworkWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val graph = CshoApp.graph ?: return Result.success()
        val account = graph.auth.currentBlocking() ?: return Result.success()
        val settings = graph.settings.current()
        if (!settings.remindHomework) return Result.success()
        if (!graph.network.isCurrentlyOnline()) return Result.success()
        val result = graph.diary.syncEverything()
        if (!result.success) return Result.success()

        val today = DateTools.todayString()
        val tomorrow = DateTools.format(DateTools.tomorrow())
        val lessons = graph.db.lessonDao().range(account.guid, today, tomorrow)
        val states = graph.db.homeworkStateDao().observeAll(account.guid).first().associateBy { it.lessonId }
        val pending = lessons.filter { lesson ->
            lesson.homework.isNotBlank() &&
                (states[lesson.id]?.status ?: 0) != HomeworkStatus.DONE.code
        }
        if (pending.isEmpty()) return Result.success()
        val now = LocalTime.now()
        if (now.hour < settings.remindHour) return Result.success()
        val preview = pending.take(4).joinToString("\n") { lesson ->
            "${lesson.subject}: ${lesson.homework.take(80)}"
        }
        Notifications.homework(applicationContext, pending.size, preview)
        return Result.success()
    }
}

class ScheduleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val graph = CshoApp.graph ?: return Result.success()
        val account = graph.auth.currentBlocking() ?: return Result.success()
        val settings = graph.settings.current()
        if (!graph.network.isCurrentlyOnline()) return Result.success()
        graph.diary.syncEverything()

        val today = DateTools.todayString()
        val lessons = graph.db.lessonDao().day(account.guid, today)
        if (lessons.isEmpty()) return Result.success()

        val first = lessons.firstOrNull()
        val text = buildString {
            append("${lessons.size} ${FormatTools.plural(lessons.size, "урок", "урока", "уроков")}")
            if (first != null) {
                append(" • первый в ${first.timeBegin.ifBlank { "—" }}: ${first.subject}")
            }
            if (settings.holidayName.isNotBlank() && settings.holidayDate.isNotBlank()) {
                DateTools.parseDate(settings.holidayDate)?.let { date ->
                    val days = DateTools.daysBetween(java.time.LocalDate.now(), date)
                    if (days in 0..30) {
                        append("\nДо ${settings.holidayName.lowercase()}: $days дн.")
                    }
                }
            }
        }
        Notifications.schedule(applicationContext, text)
        return Result.success()
    }
}

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val graph = CshoApp.graph ?: return Result.success()
        if (graph.settings.current().autoBackup) {
            graph.backup.autoBackup()
        }
        return Result.success()
    }
}
