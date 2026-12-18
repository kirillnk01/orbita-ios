package ru.orbita.shared.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import ru.orbita.shared.core.AppConfig
import ru.orbita.shared.core.DateTools
import ru.orbita.shared.core.minusDays
import ru.orbita.shared.core.plusDays
import ru.orbita.shared.core.DemoConfig
import ru.orbita.shared.data.auth.AuthRepository
import ru.orbita.shared.data.remote.OrbitaApi
import ru.orbita.shared.data.repo.Announcement
import ru.orbita.shared.data.repo.AnnouncementsRepository
import ru.orbita.shared.data.remote.orbitaBody
import ru.orbita.shared.data.settings.SettingsRepository
import ru.orbita.shared.domain.GradeCalculator
import ru.orbita.shared.domain.PinnedLessons
import ru.orbita.shared.domain.model.Account
import ru.orbita.shared.domain.model.AppSettings
import ru.orbita.shared.domain.model.Grade
import ru.orbita.shared.domain.model.HomeworkStatus
import ru.orbita.shared.domain.model.Lesson
import ru.orbita.shared.domain.model.Subject
import ru.orbita.shared.platform.BackgroundRefreshService
import ru.orbita.shared.platform.BiometricService
import ru.orbita.shared.platform.FileService
import ru.orbita.shared.platform.NotificationsService
import ru.orbita.shared.platform.PhotoPickerService

data class UiNote(
    val id: String,
    val title: String,
    val text: String,
)

data class OrbitaUiData(
    val subjects: List<SubjectWithGrades> = emptyList(),
    val lessons: List<Lesson> = emptyList(),
    val weekLessons: List<Lesson> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val homeworkDone: Set<String> = emptySet(),
    val notes: List<UiNote> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val periodLabel: String = "",
)

class OrbitaViewModel : ViewModel() {
    val api = OrbitaApi()
    val auth = AuthRepository(api)
    val settingsRepo = SettingsRepository()
    val notifications = NotificationsService()
    val biometric = BiometricService()
    val files = FileService()
    val photos = PhotoPickerService()
    val background = BackgroundRefreshService()
    private val announcementsRepo = AnnouncementsRepository()

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val accounts: StateFlow<List<Account>> = auth.accounts
    val activeAccount: StateFlow<Account?> = auth.activeAccount

    private val _data = MutableStateFlow(OrbitaUiData())
    val data: StateFlow<OrbitaUiData> = _data.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _showEsia = MutableStateFlow(false)
    val showEsia: StateFlow<Boolean> = _showEsia.asStateFlow()

    private val _privacyAccepted = MutableStateFlow(false)
    val privacyAccepted: StateFlow<Boolean> = _privacyAccepted.asStateFlow()

    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    init {
        notifications.ensureChannels()
        background.register()
        refresh()
    }

    fun update(block: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch {
            runCatching { settingsRepo.block() }
                .onFailure { _message.value = it.message ?: "Не удалось сохранить настройку" }
        }
    }

    fun setPrivacyAccepted(value: Boolean) { _privacyAccepted.value = value }
    fun openEsia() { _showEsia.value = true }
    fun closeEsia() { _showEsia.value = false }
    fun showMessage(text: String?) { _message.value = text }
    fun consumeMessage() { _message.value = null }
    fun lock() { if (settings.value.hasPin) _locked.value = true }
    fun unlock() { _locked.value = false }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepo.completeOnboarding()
            background.schedule()
        }
    }

    fun loginWithSid(sid: String) {
        viewModelScope.launch {
            _data.value = _data.value.copy(loading = true, error = null)
            val outcome = auth.loginWithSid(sid)
            _showEsia.value = false
            if (outcome.account != null) {
                refresh()
            } else {
                _data.value = _data.value.copy(loading = false, error = outcome.error)
            }
        }
    }

    fun loginWithToken(input: String) {
        viewModelScope.launch {
            _data.value = _data.value.copy(loading = true, error = null)
            val outcome = auth.loginManually(input)
            if (outcome.account != null) {
                refresh()
                outcome.error?.let { _message.value = it }
            } else {
                _data.value = _data.value.copy(loading = false, error = outcome.error)
            }
        }
    }

    fun startDemo() {
        viewModelScope.launch {
            auth.startDemo()
            settingsRepo.setDemoMode(true)
            loadData(forceDemo = true)
        }
    }

    fun switchAccount(guid: String) {
        auth.switchTo(guid)
        refresh()
    }

    fun deleteAccount(guid: String) {
        auth.delete(guid)
        refresh()
    }

    fun logout() {
        auth.logout()
        viewModelScope.launch { settingsRepo.setDemoMode(false) }
        _data.value = OrbitaUiData()
    }

    private fun refresh() {
        loadData()
    }

    private fun loadData(forceDemo: Boolean = false) {
        val account = auth.activeAccount.value ?: return
        if (forceDemo || account.guid == DemoConfig.GUID) {
            val demoLessons = DemoData.lessons()
            _data.value = OrbitaUiData(
                subjects = DemoData.subjects(),
                lessons = demoLessons,
                weekLessons = demoLessons,
                loading = false,
                periodLabel = "Демо-режим",
            )
            _locked.value = settings.value.hasPin && !_locked.value
            return
        }
        viewModelScope.launch {
            _data.value = _data.value.copy(loading = true, error = null)
            viewModelScope.launch {
                runCatching { auth.refreshSessionIfStale() }
                try {
                    val periodsResponse = api.allPeriods(
                        orbitaBody(
                            "apikey" to account.apikey.ifBlank { AppConfig.PUBLIC_API_KEY },
                            "guid" to account.guid,
                        ),
                    )
                    val periods = periodsResponse.data.orEmpty()
                    val today = DateTools.today()
                    val current = periods.firstOrNull { p ->
                        val from = DateTools.parseDate(p.dateBegin) ?: return@firstOrNull false
                        val to = DateTools.parseDate(p.dateEnd) ?: return@firstOrNull false
                        today >= from && today <= to
                    } ?: periods.firstOrNull()
                    val from = DateTools.parseDate(current?.dateBegin) ?: DateTools.academicYearStart(today)
                    val to = DateTools.parseDate(current?.dateEnd)
                        ?: kotlinx.datetime.LocalDate(academicYearStart(today).year + 1, 5, 31)
                    val parsed = api.marksByPeriod(
                        orbitaBody(
                            "apikey" to account.apikey.ifBlank { AppConfig.PUBLIC_API_KEY },
                            "guid" to account.guid,
                            "from" to DateTools.format(from),
                            "to" to DateTools.format(to),
                        ),
                    )
                    val subjects = parsed.map { dto ->
                        val subject = Subject(
                            subjectGuid = dto.subjectGuid,
                            name = dto.subject.ifBlank { "Предмет" },
                            journalGuid = dto.journalGuid,
                            teacher = dto.teacher,
                            average = 0.0,
                            serverMark = null,
                            periodName = current?.name.orEmpty(),
                            goal = 0,
                            hidden = false,
                            emoji = "",
                            shortName = "",
                            tag = "",
                            roomHint = "",
                        )
                        val grades = dto.marks.mapIndexed { index, mark ->
                            Grade(
                                id = "${dto.subjectGuid}|${mark.sysGuid}|${mark.date}|${mark.value}|$index",
                                subject = subject.name,
                                subjectGuid = subject.subjectGuid,
                                journalGuid = dto.journalGuid,
                                teacher = dto.teacher,
                                date = mark.date,
                                value = mark.value,
                                weight = mark.weight.takeIf { it > 0.0 } ?: 1.0,
                                typeName = mark.longName.ifBlank { mark.shortName.ifBlank { "Оценка" } },
                                comment = "",
                                isNew = mark.isNew && isFresh(mark.date),
                            )
                        }.sortedBy { DateTools.parseDate(it.date) }
                        val avg = GradeCalculator.average(grades)
                        SubjectWithGrades(subject.copy(average = avg), grades)
                    }.filter { it.grades.isNotEmpty() }
                    val dayIndex = (((today.toEpochDays() + 3) % 7) + 7) % 7
                    val monday = today.minusDays(dayIndex.toLong())
                    val weekLessons = (0L..6L).flatMap { offset ->
                        loadLessons(account, monday.plusDays(offset))
                    }
                    val lessons = weekLessons.filter { it.date == DateTools.format(today) }
                    val announcements = announcementsRepo.load()
                    _data.value = OrbitaUiData(
                        subjects = subjects,
                        lessons = lessons,
                        weekLessons = weekLessons,
                        announcements = announcements,
                        loading = false,
                        periodLabel = current?.name.orEmpty().ifBlank { "Текущий период" },
                    )
                } catch (error: Exception) {
                    _data.value = _data.value.copy(
                        loading = false,
                        error = error.message ?: "Не удалось загрузить данные",
                    )
                }
            }
        }
    }

    private fun academicYearStart(today: kotlinx.datetime.LocalDate): kotlinx.datetime.LocalDate =
        DateTools.academicYearStart(today)

    private fun isFresh(date: String): Boolean {
        val parsed = DateTools.parseDate(date) ?: return false
        return DateTools.daysBetween(parsed, DateTools.today()).let { it in -1..7 }
    }

    private suspend fun loadLessons(account: Account, today: kotlinx.datetime.LocalDate): List<Lesson> {
        return runCatching {
            val response = api.diaryDay(
                orbitaBody(
                    "apikey" to account.apikey.ifBlank { AppConfig.PUBLIC_API_KEY },
                    "guid" to account.guid,
                    "date" to DateTools.format(today),
                ),
            )
            response.data.orEmpty().mapIndexed { index, dto ->
                Lesson(
                    id = "${account.guid}|${dto.date}|$index|${dto.subjectGuid}",
                    date = dto.date,
                    number = dto.number.toIntOrNull() ?: (index + 1),
                    timeBegin = dto.timeBegin,
                    timeEnd = dto.timeEnd,
                    subject = dto.subject,
                    teacher = dto.teacher,
                    cabinet = dto.cabinet,
                    topic = dto.topic,
                    homework = dto.homework,
                    previousHomework = dto.previousHomework?.homework.orEmpty(),
                    journalGuid = dto.journalGuid,
                    subjectGuid = dto.subjectGuid,
                    teacherGuid = dto.teacherGuid,
                    gradeType = dto.gradeType,
                    marks = dto.marks.map { it.value.toString() },
                    absences = emptyList(),
                    notes = dto.notes,
                    controlWork = false,
                    isCustom = false,
                    changed = false,
                    status = HomeworkStatus.NONE,
                    homeworkNote = "",
                    homeworkPhoto = "",
                    updatedAt = 0L,
                )
            }
        }.getOrDefault(emptyList())
    }

    /** Загружает уроки на неделю с понедельника [monday] (7 дней). */
    fun loadWeek(monday: kotlinx.datetime.LocalDate) {
        val account = auth.activeAccount.value ?: return
        if (account.guid == DemoConfig.GUID) return
        viewModelScope.launch {
            val list = (0L..6L).flatMap { offset ->
                loadLessons(account, monday.plusDays(offset))
            }
            if (list.isNotEmpty()) {
                _data.value = _data.value.copy(
                    weekLessons = list,
                    lessons = list.filter { it.date == DateTools.todayString() },
                )
            }
        }
    }

    fun toggleHomeworkDone(lessonId: String) {
        val current = _data.value.homeworkDone
        val next = if (lessonId in current) current - lessonId else current + lessonId
        _data.value = _data.value.copy(homeworkDone = next)
    }

    fun addNote(title: String, text: String) {
        val cleanTitle = title.trim().ifBlank { "Заметка" }
        val note = UiNote(
            id = "note-${kotlinx.datetime.Clock.System.now().toEpochMilliseconds()}",
            title = cleanTitle,
            text = text.trim(),
        )
        _data.value = _data.value.copy(notes = listOf(note) + _data.value.notes)
    }

    fun removeNote(id: String) {
        _data.value = _data.value.copy(notes = _data.value.notes.filterNot { it.id == id })
    }

    fun markSubjectSeen(subjectGuid: String) {
        _data.value = _data.value.copy(
            subjects = _data.value.subjects.map { item ->
                if (item.subject.subjectGuid == subjectGuid) {
                    item.copy(grades = item.grades.map { it.copy(isNew = false) })
                } else item
            },
        )
    }

    fun markAllSeen() {
        _data.value = _data.value.copy(
            subjects = _data.value.subjects.map { item ->
                item.copy(grades = item.grades.map { it.copy(isNew = false) })
            },
        )
    }

    fun toggleSubjectPin(subjectGuid: String) {
        if (subjectGuid.isBlank()) return
        viewModelScope.launch {
            val current = settingsRepo.current().pinnedLessons
            settingsRepo.setPinnedLessons(PinnedLessons.toggle(current, "g:$subjectGuid"))
        }
    }

    fun orderedSubjects(subjectSort: Int = 1, pinnedCsv: String = ""): List<SubjectWithGrades> {
        val all = _data.value.subjects
        val byKey = all.associateBy { "g:${it.subject.subjectGuid}" }
        val pinnedKeys = PinnedLessons.parse(pinnedCsv)
        val pinned = pinnedKeys.mapNotNull { byKey[it] }
        val pinnedGuids = pinned.map { it.subject.subjectGuid }.toSet()
        val rest = all.filterNot { it.subject.subjectGuid in pinnedGuids }
        fun lastGradeDay(item: SubjectWithGrades): Int = item.grades.maxOfOrNull {
            DateTools.parseDate(it.date)?.toEpochDays() ?: Int.MIN_VALUE
        } ?: Int.MIN_VALUE
        val sortedRest = when (subjectSort) {
            1 -> rest.sortedBy { it.subject.name.trim().lowercase() }
            else -> rest.sortedWith(
                compareByDescending<SubjectWithGrades> { it.hasNewGrades }
                    .thenByDescending { lastGradeDay(it) },
            )
        }
        return (pinned + sortedRest).map { item ->
            val ordered = if (subjectSort == 1) {
                item.grades.sortedBy { DateTools.parseDate(it.date)?.toEpochDays() ?: Int.MAX_VALUE }
            } else {
                item.grades.sortedByDescending { DateTools.parseDate(it.date)?.toEpochDays() ?: Int.MIN_VALUE }
            }
            item.copy(grades = ordered)
        }
    }

    fun testNotification() {
        val ok = notifications.notifyTest()
        _message.value = if (ok) "Тестовое уведомление отправлено" else "Разрешите уведомления в настройках iOS"
    }

    fun exportReportCardPng() {
        viewModelScope.launch {
            val subjects = orderedSubjects()
            val lines = buildList {
                add("Табель — ${auth.activeAccount.value?.name.orEmpty()}")
                subjects.forEach { item ->
                    val avg = GradeCalculator.format(GradeCalculator.average(item.grades))
                    add("${item.subject.name}: ${item.grades.joinToString { it.value.toString() }}  средний $avg")
                }
            }
            val bytes = ru.orbita.shared.platform.renderReportCardPng(lines)
            val ok = files.shareFile("orbita-tabel.png", "image/png", bytes)
            _message.value = if (ok) "Табель готов к отправке" else "Не удалось сформировать файл"
        }
    }

    fun exportBackupJson() {
        viewModelScope.launch {
            val account = auth.activeAccount.value
            val state = settings.value
            val json = JsonObject(
                mapOf(
                    "version" to kotlinx.serialization.json.JsonPrimitive(1),
                    "createdAt" to kotlinx.serialization.json.JsonPrimitive(
                        kotlinx.datetime.Clock.System.now().toEpochMilliseconds(),
                    ),
                    "accountName" to kotlinx.serialization.json.JsonPrimitive(account?.name.orEmpty()),
                    "settings" to kotlinx.serialization.json.JsonPrimitive(
                        "themeMode=${state.themeMode};accent=${state.accentSeed};" +
                            "newGradeChipBorderEnabled=${state.newGradeChipBorderEnabled};" +
                            "newGradeChipBorderWidthDp=${state.newGradeChipBorderWidthDp};" +
                            "newGradeCardBorderEnabled=${state.newGradeCardBorderEnabled};" +
                            "newGradeCardBorderWidthDp=${state.newGradeCardBorderWidthDp}",
                    ),
                ),
            ).toString()
            val ok = files.shareFile("orbita-backup.json", "application/json", json.encodeToByteArray())
            _message.value = if (ok) "Резервная копия готова" else "Не удалось создать копию"
        }
    }

    fun pickBackup() {
        files.pickFile("application/json") { bytes, name ->
            _message.value = if (bytes != null) {
                "Выбран файл: ${name ?: "резервная копия"}"
            } else {
                "Файл не выбран"
            }
        }
    }

    fun pickWallpaper() {
        photos.pickPhoto { bytes ->
            if (bytes != null) {
                val name = "wallpaper_${kotlinx.datetime.Clock.System.now().toEpochMilliseconds()}.jpg"
                val saved = files.saveFile(name, "image/jpeg", bytes)
                if (saved) {
                    viewModelScope.launch { settingsRepo.setWallpaper(name) }
                    _message.value = "Обои сохранены"
                }
            }
        }
    }

    fun authenticateBiometric() {
        if (!biometric.isAvailable()) {
            _message.value = "Биометрия недоступна на устройстве"
            return
        }
        biometric.authenticate("Вход в «Орбиту»") { ok ->
            if (ok) {
                _locked.value = false
                _message.value = "Личность подтверждена"
            } else {
                _message.value = "Не удалось подтвердить личность"
            }
        }
    }

    fun setPin(pin: String) {
        if (pin.length != 4 || pin.any { !it.isDigit() }) {
            _message.value = "PIN должен состоять из 4 цифр"
            return
        }
        viewModelScope.launch {
            settingsRepo.setPin(pin)
            _message.value = "PIN сохранён"
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            settingsRepo.clearPin()
            _message.value = "PIN удалён"
        }
    }

    fun checkPin(pin: String): Boolean {
        val s = settings.value
        return s.hasPin && ru.orbita.shared.data.settings.pinMatches(pin, s.pinHash, s.pinSalt)
    }

    fun verifyPin(pin: String, onResult: (Boolean) -> Unit) {
        val s = settings.value
        onResult(ru.orbita.shared.data.settings.pinMatches(pin, s.pinHash, s.pinSalt))
    }
}
