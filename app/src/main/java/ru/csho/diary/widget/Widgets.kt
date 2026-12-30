package ru.csho.diary.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first
import ru.csho.diary.CshoApp
import ru.csho.diary.core.DateTools
import ru.csho.diary.core.FormatTools
import ru.csho.diary.domain.model.HomeworkStatus

// Цвета берём из GlanceTheme (Material You), а не из статичных hex:
// виджеты автоматически подхватывают системную палитру.

class ScheduleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val lessons = loadLessons(context)
        provideContent { WidgetFrame(title = "Сегодня", subtitle = DateTools.weekdayName(DateTools.today())) {
            if (lessons.isEmpty()) {
                WidgetLine("Нет уроков или данные ещё не загружены", GlanceTheme.colors.onSurfaceVariant)
            } else {
                lessons.forEach { lesson ->
                    Row(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(
                            lesson.first,
                            style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            modifier = GlanceModifier.padding(end = 8.dp),
                        )
                        Column {
                            Text(
                                lesson.second,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                lesson.third,
                                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        } }
    }

    private suspend fun loadLessons(context: Context): List<Triple<String, String, String>> {
        val graph = CshoApp.graph ?: return emptyList()
        val account = graph.auth.currentBlocking() ?: return emptyList()
        return graph.db.lessonDao().day(account.guid, DateTools.todayString()).take(5).map { lesson ->
            Triple(
                lesson.timeBegin.ifBlank { "${lesson.number}." },
                lesson.subject,
                lesson.homework.takeIf { it.isNotBlank() }?.let { "Домашнее задание: ${it.take(32)}" }.orEmpty(),
            )
        }
    }
}

class ScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScheduleWidget()
}

class GradesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadGrades(context)
        provideContent {
            WidgetFrame(title = "Средний балл", subtitle = "за последние оценки") {
                Text(
                    if (data.average > 0) FormatTools.number(data.average, 2) else "—",
                    style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 30.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    data.latest,
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                    maxLines = 2,
                )
            }
        }
    }

    private suspend fun loadGrades(context: Context): GradesSnapshot {
        val graph = CshoApp.graph ?: return GradesSnapshot(0.0, "")
        val account = graph.auth.currentBlocking() ?: return GradesSnapshot(0.0, "")
        val grades = graph.db.gradeDao().all(account.guid)
        if (grades.isEmpty()) return GradesSnapshot(0.0, "Оценок пока нет")
        val recent = grades.take(20)
        val weight = recent.sumOf { if (it.weight > 0.0) it.weight else 1.0 }
        val average = if (weight > 0.0) {
            recent.sumOf { it.value * (if (it.weight > 0.0) it.weight else 1.0) } / weight
        } else {
            0.0
        }
        val latest = recent.firstOrNull()?.let { "${it.subject}: ${it.value}" }.orEmpty()
        return GradesSnapshot(average, latest)
    }
}

private data class GradesSnapshot(val average: Double, val latest: String)

class GradesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GradesWidget()
}

class UpcomingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val text = loadUpcoming(context)
        provideContent {
            WidgetFrame(title = "Скоро", subtitle = "контрольные и домашние") {
                WidgetLine(text.first, GlanceTheme.colors.primary)
                if (text.second.isNotBlank()) {
                    Text(
                        text.second,
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    private suspend fun loadUpcoming(context: Context): Pair<String, String> {
        val graph = CshoApp.graph ?: return "Нет данных" to ""
        val account = graph.auth.currentBlocking() ?: return "Войдите в аккаунт" to ""
        val today = DateTools.today()
        val dates = (0..3).map { DateTools.format(today.plusDays(it.toLong())) }
        val states = graph.db.homeworkStateDao().observeAll(account.guid)
        val lessons = graph.db.lessonDao().observeDays(account.guid, dates)
        val all = runCatching { lessons.first() }.getOrDefault(emptyList())
        val stateMap = runCatching {
            states.first().associateBy { it.lessonId }
        }.getOrDefault(emptyMap())
        val control = all.firstOrNull { it.controlWork }
        if (control != null) {
            return "Контрольная: ${control.subject}" to control.date
        }
        val pending = all.firstOrNull { lesson ->
            lesson.homework.isNotBlank() &&
                (stateMap[lesson.id]?.status ?: 0) != HomeworkStatus.DONE.code
        }
        return if (pending != null) "ДЗ: ${pending.subject}" to pending.homework.take(64)
        else "Всё спокойно" to "Нет срочных работ"
    }
}

class UpcomingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UpcomingWidget()
}

@Composable
private fun WidgetFrame(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    GlanceTheme {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.background)
                .padding(12.dp),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    subtitle,
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun WidgetLine(text: String, color: ColorProvider) {
    Text(
        text,
        style = TextStyle(color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium),
        maxLines = 2,
    )
}

class NextLessonWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadNextLesson()
        provideContent {
            WidgetFrame(title = "Следующий урок", subtitle = data.third) {
                if (data.first.isBlank()) {
                    WidgetLine("Уроков больше нет", GlanceTheme.colors.onSurfaceVariant)
                } else {
                    WidgetLine(data.first, GlanceTheme.colors.primary)
                    if (data.second.isNotBlank()) {
                        Text(
                            data.second,
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }

    private suspend fun loadNextLesson(): Triple<String, String, String> {
        val empty = Triple("", "", "")
        val graph = CshoApp.graph ?: return empty
        val account = graph.auth.currentBlocking() ?: return empty
        val cal = java.util.Calendar.getInstance()
        val now = String.format(
            java.util.Locale.US,
            "%02d:%02d",
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE),
        )
        val today = DateTools.today()
        val todayLessons = graph.db.lessonDao().day(account.guid, DateTools.todayString())
        val nextToday = todayLessons.firstOrNull { it.timeBegin.isBlank() || it.timeBegin >= now }
        if (nextToday != null) {
            return Triple(
                "${nextToday.number}. ${nextToday.subject}",
                lessonDetails(nextToday),
                "сегодня",
            )
        }
        for (offset in 1..7) {
            val date = today.plusDays(offset.toLong())
            val first = graph.db.lessonDao().day(account.guid, DateTools.format(date)).firstOrNull()
                ?: continue
            return Triple(
                "${first.number}. ${first.subject}",
                lessonDetails(first),
                if (offset == 1) "завтра" else DateTools.format(date),
            )
        }
        return empty
    }

    private fun lessonDetails(lesson: ru.csho.diary.data.local.LessonEntity): String =
        listOfNotNull(
            lesson.timeBegin.takeIf { it.isNotBlank() }?.let { begin ->
                if (lesson.timeEnd.isNotBlank()) "$begin–${lesson.timeEnd}" else begin
            },
            lesson.cabinet.takeIf { it.isNotBlank() }?.let { "каб. $it" },
            lesson.teacher.takeIf { it.isNotBlank() },
        ).joinToString(" • ")
}

class NextLessonWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextLessonWidget()
}

class HomeworkWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val rows = loadHomework()
        provideContent {
            WidgetFrame(title = "Домашнее задание", subtitle = "на сегодня") {
                if (rows.isEmpty()) {
                    WidgetLine("Домашка не задана", GlanceTheme.colors.onSurfaceVariant)
                } else {
                    rows.forEach { (subject, text) ->
                        Column(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(
                                subject,
                                style = TextStyle(
                                    color = GlanceTheme.colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                text,
                                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }
    }

    private suspend fun loadHomework(): List<Pair<String, String>> {
        val graph = CshoApp.graph ?: return emptyList()
        val account = graph.auth.currentBlocking() ?: return emptyList()
        val lessons = graph.db.lessonDao().day(account.guid, DateTools.todayString())
        val states = runCatching {
            graph.db.homeworkStateDao().observeAll(account.guid).first()
        }.getOrDefault(emptyList())
        val stateMap = states.associateBy { it.lessonId }
        return lessons
            .filter { it.homework.isNotBlank() }
            .take(4)
            .map { lesson ->
                val done = (stateMap[lesson.id]?.status ?: 0) == HomeworkStatus.DONE.code
                lesson.subject to ((if (done) "✓ " else "") + lesson.homework.take(80))
            }
    }
}

class HomeworkWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HomeworkWidget()
}

class SubjectAveragesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val rows = loadAverages()
        provideContent {
            WidgetFrame(title = "Оценки по предметам", subtitle = "средний балл") {
                if (rows.isEmpty()) {
                    WidgetLine("Оценок пока нет", GlanceTheme.colors.onSurfaceVariant)
                } else {
                    rows.forEach { (name, average) ->
                        Row(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(
                                name,
                                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight(),
                            )
                            Text(
                                FormatTools.number(average, 2),
                                style = TextStyle(
                                    color = GlanceTheme.colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    private suspend fun loadAverages(): List<Pair<String, Double>> {
        val graph = CshoApp.graph ?: return emptyList()
        val account = graph.auth.currentBlocking() ?: return emptyList()
        val grades = graph.db.gradeDao().all(account.guid).filter { !it.isDeleted }
        if (grades.isEmpty()) return emptyList()
        return grades.groupBy { it.subjectGuid }
            .map { (_, list) ->
                val weight = list.sumOf { if (it.weight > 0.0) it.weight else 1.0 }
                val sum = list.sumOf { it.value * (if (it.weight > 0.0) it.weight else 1.0) }
                val average = if (weight > 0.0) sum / weight else 0.0
                list.first().subject to average
            }
            .sortedByDescending { it.second }
            .take(5)
    }
}

class SubjectAveragesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SubjectAveragesWidget()
}

class BellsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bells = loadBells()
        provideContent {
            WidgetFrame(title = "Звонки", subtitle = "расписание звонков") {
                if (bells.isEmpty()) {
                    WidgetLine("Звонков пока нет", GlanceTheme.colors.onSurfaceVariant)
                } else {
                    bells.forEach { bell ->
                        Row(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(
                                "${bell.first}.",
                                style = TextStyle(
                                    color = GlanceTheme.colors.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                modifier = GlanceModifier.padding(end = 8.dp),
                            )
                            Text(
                                bell.second,
                                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }

    private suspend fun loadBells(): List<Pair<Int, String>> {
        val graph = CshoApp.graph ?: return emptyList()
        val account = graph.auth.currentBlocking() ?: return emptyList()
        return graph.db.bellDao().all(account.guid).map { bell ->
            val time = if (bell.start.isNotBlank() && bell.end.isNotBlank()) {
                "${bell.start}–${bell.end}"
            } else {
                bell.start.ifBlank { bell.name }
            }
            bell.number to time
        }
    }
}

class BellsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BellsWidget()
}
