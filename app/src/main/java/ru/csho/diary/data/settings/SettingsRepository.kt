package ru.csho.diary.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.csho.diary.core.AppConfig
import ru.csho.diary.core.PinManager
import ru.csho.diary.data.local.AccountCrypto
import ru.csho.diary.domain.model.AppSettings
import ru.csho.diary.work.WorkScheduler

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = AppConfig.SETTINGS_NAME)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val onboarding = booleanPreferencesKey("onboarding_done")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val amoled = booleanPreferencesKey("amoled")
        val themeMode = intPreferencesKey("theme_mode")
        val appIconDark = booleanPreferencesKey("app_icon_dark")
        val accentSeed = intPreferencesKey("accent_seed")
        val fontStyle = intPreferencesKey("font_style")
        val cornerStyle = intPreferencesKey("corner_style")
        val navStyle = intPreferencesKey("nav_style")
        val gradeShape = intPreferencesKey("grade_shape")
        val gradeShapeId = stringPreferencesKey("grade_shape_id")
        val lockShapeId = stringPreferencesKey("lock_shape_id")
        val widgetShapeId = stringPreferencesKey("widget_shape_id")
        val subjectSort = intPreferencesKey("subject_sort")
        val newGradeHighlightEnabled = booleanPreferencesKey("new_grade_highlight_enabled")
        val newGradeChipBorderWidth = floatPreferencesKey("new_grade_chip_border_width_dp")
        val newGradeCardBorderEnabled = booleanPreferencesKey("new_grade_card_border_enabled")
        val newGradeCardBorderWidth = floatPreferencesKey("new_grade_card_border_width_dp")
        val newGradeHighlightColor = intPreferencesKey("new_grade_highlight_color")
        val newGradeCardBorderColor = intPreferencesKey("new_grade_card_border_color")
        val uiScale = intPreferencesKey("ui_scale")
        val periodKind = intPreferencesKey("selected_period_type")
        val periodSysGuid = stringPreferencesKey("selected_period_guid")
        val periodSystem = intPreferencesKey("period_system")
        val wallpaper = stringPreferencesKey("wallpaper_uri")
        val wallpaperBlur = intPreferencesKey("wallpaper_blur")
        val wallpaperDim = intPreferencesKey("wallpaper_dim")
        val avatarPath = stringPreferencesKey("avatar_path")
        val pinHash = stringPreferencesKey("pin_hash")
        val pinSalt = stringPreferencesKey("pin_salt")
        val decoyPinHash = stringPreferencesKey("decoy_pin_hash")
        val decoyPinSalt = stringPreferencesKey("decoy_pin_salt")
        val biometric = booleanPreferencesKey("biometric")
        val panicEnabled = booleanPreferencesKey("panic_enabled")
        val shakePanic = booleanPreferencesKey("shake_panic")
        val hideBadGrades = booleanPreferencesKey("hide_bad_grades")
        val compactSchedule = booleanPreferencesKey("compact_schedule")
        val searchEngine = intPreferencesKey("search_engine")
        val holidayName = stringPreferencesKey("holiday_name")
        val holidayDate = stringPreferencesKey("holiday_date")
        val remindHomework = booleanPreferencesKey("remind_homework")
        val remindHour = intPreferencesKey("remind_hour")
        val remindMinute = intPreferencesKey("remind_minute")
        val autoBackup = booleanPreferencesKey("auto_backup")
        val dndDuringLessons = booleanPreferencesKey("dnd_during_lessons")
        val smartTraffic = booleanPreferencesKey("smart_traffic")
        val haptics = booleanPreferencesKey("haptics")
        val coachMarksDone = booleanPreferencesKey("coach_marks_done")
        val firstLessonReminder = booleanPreferencesKey("first_lesson_reminder")
        val firstLessonMinutes = intPreferencesKey("first_lesson_minutes")
        val backpackEnabled = booleanPreferencesKey("backpack_enabled")
        val showOnlyImportant = booleanPreferencesKey("show_only_important")
        val gradeThreshold = floatPreferencesKey("grade_threshold")
        val debugUnlocked = booleanPreferencesKey("debug_unlocked")
        val hideSubjectsInStats = booleanPreferencesKey("hide_subjects_in_stats")
        val bellCustom = booleanPreferencesKey("bell_custom")
        val dashboardOrder = stringPreferencesKey("dashboard_order")
        val dashboardHidden = stringPreferencesKey("dashboard_hidden")
        val dashboardConfigured = booleanPreferencesKey("dashboard_configured")
        val pinnedLessons = stringPreferencesKey("pinned_lessons")
        val trackedSubjects = stringPreferencesKey("tracked_subjects")
        val gradeNotificationTimeout = intPreferencesKey("grade_notification_timeout")
        val autoUpdateCheck = booleanPreferencesKey("auto_update_check")
        val showPeriodAverages = booleanPreferencesKey("show_period_averages")
        val autoMarkGradesRead = booleanPreferencesKey("auto_mark_grades_read")
        val notificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val gradeNotifyHour = intPreferencesKey("grade_notify_hour")
        val gradeNotifyMinute = intPreferencesKey("grade_notify_minute")
        val resultsNotified = stringPreferencesKey("results_notified")
        val batteryPromptShown = booleanPreferencesKey("battery_prompt_shown")
        val tutorialHomeCompleted = booleanPreferencesKey("tutorial_home_completed")
        val tutorialScheduleCompleted = booleanPreferencesKey("tutorial_schedule_completed")
        val tutorialGradesCompleted = booleanPreferencesKey("tutorial_grades_completed")
        val tutorialDisabled = booleanPreferencesKey("tutorial_disabled")

        // Демо-режим: отдельные ключи, реальная сессия не затрагивается.
        val demoMode = booleanPreferencesKey("demo_mode")
        val demoPrevActive = stringPreferencesKey("demo_prev_active_guid")
        val demoSeededAt = longPreferencesKey("demo_seeded_at")

        // Устаревшие ключи: в старых версиях здесь открыто лежали демо-токены.
        // Оставлены только для очистки при обновлении/выходе из демо.
        val legacyDemoGuid = stringPreferencesKey("demo_guid")
        val legacyDemoApikey = stringPreferencesKey("demo_apikey")
        val legacyDemoSid = stringPreferencesKey("demo_sid")
        val legacyDemoSessionId = stringPreferencesKey("demo_session_id")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            onboardingDone = prefs[Keys.onboarding] ?: false,
            dynamicColor = prefs[Keys.dynamicColor] ?: false,
            amoled = prefs[Keys.amoled] ?: false,
            themeMode = prefs[Keys.themeMode] ?: 0,
            appIconDark = prefs[Keys.appIconDark] ?: false,
            accentSeed = prefs[Keys.accentSeed] ?: 0xFFB57BFF.toInt(),
            fontStyle = prefs[Keys.fontStyle] ?: 0,
            cornerStyle = prefs[Keys.cornerStyle] ?: 0,
            navStyle = prefs[Keys.navStyle] ?: 0,
            gradeShape = prefs[Keys.gradeShape] ?: 2,
            gradeShapeId = prefs[Keys.gradeShapeId]
                ?: ru.csho.diary.ui.theme.ShapeLibrary.legacyGradeShape(prefs[Keys.gradeShape] ?: 2),
            lockShapeId = prefs[Keys.lockShapeId] ?: ru.csho.diary.ui.theme.ShapeLibrary.RANDOM_ID,
            widgetShapeId = prefs[Keys.widgetShapeId] ?: ru.csho.diary.ui.theme.ShapeLibrary.DEFAULT_WIDGET_ID,
            subjectSort = prefs[Keys.subjectSort] ?: 1,
            newGradeHighlightEnabled = prefs[Keys.newGradeHighlightEnabled] ?: true,
            newGradeChipBorderWidthDp = prefs[Keys.newGradeChipBorderWidth] ?: 2f,
            newGradeCardBorderEnabled = prefs[Keys.newGradeCardBorderEnabled] ?: false,
            newGradeCardBorderWidthDp = prefs[Keys.newGradeCardBorderWidth] ?: 2f,
            newGradeHighlightColor = prefs[Keys.newGradeHighlightColor] ?: 0xFFFFB300.toInt(),
            newGradeCardBorderColor = prefs[Keys.newGradeCardBorderColor] ?: 0xFFE53935.toInt(),
            uiScale = prefs[Keys.uiScale] ?: 1,
            periodKind = prefs[Keys.periodKind] ?: 0,
            periodSysGuid = prefs[Keys.periodSysGuid] ?: "",
            periodSystem = prefs[Keys.periodSystem] ?: 0,
            wallpaperUri = prefs[Keys.wallpaper] ?: "",
            wallpaperBlur = prefs[Keys.wallpaperBlur] ?: 12,
            wallpaperDim = prefs[Keys.wallpaperDim] ?: 20,
            avatarPath = prefs[Keys.avatarPath] ?: "",
            pinHash = prefs[Keys.pinHash] ?: "",
            pinSalt = prefs[Keys.pinSalt] ?: "",
            decoyPinHash = prefs[Keys.decoyPinHash] ?: "",
            decoyPinSalt = prefs[Keys.decoyPinSalt] ?: "",
            biometric = prefs[Keys.biometric] ?: false,
            panicEnabled = prefs[Keys.panicEnabled] ?: false,
            shakePanic = prefs[Keys.shakePanic] ?: true,
            hideBadGrades = prefs[Keys.hideBadGrades] ?: false,
            compactSchedule = prefs[Keys.compactSchedule] ?: false,
            searchEngine = prefs[Keys.searchEngine] ?: 1,
            holidayName = prefs[Keys.holidayName] ?: "Осенние каникулы",
            holidayDate = prefs[Keys.holidayDate] ?: "",
            remindHomework = prefs[Keys.remindHomework] ?: true,
            remindHour = prefs[Keys.remindHour] ?: 19,
            remindMinute = prefs[Keys.remindMinute] ?: 0,
            autoBackup = prefs[Keys.autoBackup] ?: false,
            dndDuringLessons = prefs[Keys.dndDuringLessons] ?: false,
            smartTraffic = prefs[Keys.smartTraffic] ?: true,
            haptics = prefs[Keys.haptics] ?: true,
            coachMarksDone = prefs[Keys.coachMarksDone] ?: false,
            firstLessonReminder = prefs[Keys.firstLessonReminder] ?: false,
            firstLessonMinutes = prefs[Keys.firstLessonMinutes] ?: 40,
            backpackEnabled = prefs[Keys.backpackEnabled] ?: true,
            showOnlyImportant = prefs[Keys.showOnlyImportant] ?: true,
            gradeThreshold = (prefs[Keys.gradeThreshold] ?: 3.55f).toDouble(),
            debugUnlocked = prefs[Keys.debugUnlocked] ?: false,
            hideSubjectsInStats = prefs[Keys.hideSubjectsInStats] ?: false,
            bellScheduleCustom = prefs[Keys.bellCustom] ?: false,
            dashboardOrder = prefs[Keys.dashboardOrder] ?: "",
            dashboardHidden = prefs[Keys.dashboardHidden] ?: "",
            dashboardConfigured = prefs[Keys.dashboardConfigured] ?: false,
            pinnedLessons = prefs[Keys.pinnedLessons] ?: "",
            trackedSubjects = prefs[Keys.trackedSubjects] ?: "",
            gradeNotificationTimeoutSec = prefs[Keys.gradeNotificationTimeout] ?: 30,
            autoUpdateCheck = prefs[Keys.autoUpdateCheck] ?: true,
            showPeriodAverages = prefs[Keys.showPeriodAverages] ?: true,
            autoMarkGradesRead = prefs[Keys.autoMarkGradesRead] ?: false,
            notificationsEnabled = prefs[Keys.notificationsEnabled] ?: true,
            gradeNotifyHour = prefs[Keys.gradeNotifyHour] ?: 8,
            gradeNotifyMinute = prefs[Keys.gradeNotifyMinute] ?: 0,
            batteryPromptShown = prefs[Keys.batteryPromptShown] ?: false,
            tutorialHomeCompleted = prefs[Keys.tutorialHomeCompleted] ?: false,
            tutorialScheduleCompleted = prefs[Keys.tutorialScheduleCompleted] ?: false,
            tutorialGradesCompleted = prefs[Keys.tutorialGradesCompleted] ?: false,
            tutorialDisabled = prefs[Keys.tutorialDisabled] ?: false,
            demoMode = prefs[Keys.demoMode] ?: false,
            demoSeededAt = prefs[Keys.demoSeededAt] ?: 0L,
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun completeOnboarding() = edit { it[Keys.onboarding] = true }

    suspend fun replayOnboarding() = edit {
        it[Keys.onboarding] = false
        it[Keys.coachMarksDone] = false
    }

    suspend fun setDynamicColor(value: Boolean) = edit { it[Keys.dynamicColor] = value }
    suspend fun setAmoled(value: Boolean) = edit { it[Keys.amoled] = value }
    suspend fun setThemeMode(value: Int) = edit { it[Keys.themeMode] = value }
    suspend fun setAppIconDark(value: Boolean) = edit { it[Keys.appIconDark] = value }
    suspend fun setAccent(value: Int) = edit { it[Keys.accentSeed] = value }
    suspend fun setFont(value: Int) = edit { it[Keys.fontStyle] = value }
    suspend fun setCorners(value: Int) = edit { it[Keys.cornerStyle] = value }
    suspend fun setNavStyle(value: Int) = edit { it[Keys.navStyle] = value }
    suspend fun setGradeShape(value: Int) = edit { it[Keys.gradeShape] = value }
    suspend fun setGradeShapeId(value: String) = edit { it[Keys.gradeShapeId] = value }
    suspend fun setLockShapeId(value: String) = edit { it[Keys.lockShapeId] = value }
    suspend fun setWidgetShapeId(value: String) = edit { it[Keys.widgetShapeId] = value }
    suspend fun setSubjectSort(value: Int) = edit { it[Keys.subjectSort] = value }
    suspend fun setNewGradeHighlightEnabled(value: Boolean) = edit { it[Keys.newGradeHighlightEnabled] = value }
    suspend fun setNewGradeChipBorderWidth(value: Float) = edit {
        it[Keys.newGradeChipBorderWidth] = value.coerceIn(1f, 4f)
    }
    suspend fun setNewGradeCardBorderEnabled(value: Boolean) = edit { it[Keys.newGradeCardBorderEnabled] = value }
    suspend fun setNewGradeCardBorderWidth(value: Float) = edit {
        it[Keys.newGradeCardBorderWidth] = value.coerceIn(1f, 4f)
    }
    suspend fun setNewGradeHighlightColor(value: Int) = edit { it[Keys.newGradeHighlightColor] = value }
    suspend fun setNewGradeCardBorderColor(value: Int) = edit { it[Keys.newGradeCardBorderColor] = value }
    suspend fun setUiScale(value: Int) = edit { it[Keys.uiScale] = value }
    suspend fun setShowPeriodAverages(value: Boolean) =
        edit { it[Keys.showPeriodAverages] = value }

    /** Автоматически отмечать новые оценки прочитанными при открытии «Оценок». */
    suspend fun setAutoMarkGradesRead(value: Boolean) =
        edit { it[Keys.autoMarkGradesRead] = value }

    // --- Интерактивное обучение -------------------------------------------

    suspend fun setTutorialHomeCompleted() = edit { it[Keys.tutorialHomeCompleted] = true }
    suspend fun setTutorialScheduleCompleted() = edit { it[Keys.tutorialScheduleCompleted] = true }
    suspend fun setTutorialGradesCompleted() = edit { it[Keys.tutorialGradesCompleted] = true }
    suspend fun setTutorialDisabled(value: Boolean) = edit { it[Keys.tutorialDisabled] = value }

    /** Сбросить пройденные подсказки, чтобы пройти обучение заново. */
    suspend fun resetTutorials() = edit {
        it[Keys.tutorialHomeCompleted] = false
        it[Keys.tutorialScheduleCompleted] = false
        it[Keys.tutorialGradesCompleted] = false
        it[Keys.tutorialDisabled] = false
    }

    /** Полная очистка DataStore (кнопка «Удалить всё»). */
    suspend fun resetAll() = edit { it.clear() }

    /** Тип периода «Оценок»: QUARTER / SEMESTER / YEAR. */
    suspend fun setPeriodKind(value: Int) = edit { it[Keys.periodKind] = value }

    /** Система учебных периодов: 0 — четверти и полугодия, 1 — триместры. */
    suspend fun setPeriodSystem(value: Int) = edit { it[Keys.periodSystem] = value }

    /** Выбранный период по sysGuid: пустая строка — «как сейчас». */
    suspend fun setPeriodSysGuid(value: String) = edit { it[Keys.periodSysGuid] = value }
    suspend fun setWallpaper(uri: String) = edit { it[Keys.wallpaper] = uri }
    suspend fun setAvatar(path: String) = edit { it[Keys.avatarPath] = path }
    suspend fun setWallpaperBlur(value: Int) = edit { it[Keys.wallpaperBlur] = value }
    suspend fun setWallpaperDim(value: Int) = edit { it[Keys.wallpaperDim] = value }
    suspend fun setBiometric(value: Boolean) = edit { it[Keys.biometric] = value }
    suspend fun setPanicEnabled(value: Boolean) = edit { it[Keys.panicEnabled] = value }
    suspend fun setShakePanic(value: Boolean) = edit { it[Keys.shakePanic] = value }
    suspend fun setHideBadGrades(value: Boolean) = edit { it[Keys.hideBadGrades] = value }
    suspend fun setCompactSchedule(value: Boolean) = edit { it[Keys.compactSchedule] = value }
    suspend fun setSearchEngine(value: Int) = edit { it[Keys.searchEngine] = value }
    suspend fun setHoliday(name: String, date: String) = edit {
        it[Keys.holidayName] = name
        it[Keys.holidayDate] = date
    }

    suspend fun setHomeworkReminder(enabled: Boolean, hour: Int, minute: Int) = edit {
        it[Keys.remindHomework] = enabled
        it[Keys.remindHour] = hour
        it[Keys.remindMinute] = minute
    }

    suspend fun setAutoBackup(value: Boolean) = edit { it[Keys.autoBackup] = value }
    suspend fun setDnd(value: Boolean) = edit { it[Keys.dndDuringLessons] = value }
    suspend fun setSmartTraffic(value: Boolean) = edit { it[Keys.smartTraffic] = value }
    suspend fun setHaptics(value: Boolean) = edit { it[Keys.haptics] = value }
    suspend fun setCoachMarksDone() = edit { it[Keys.coachMarksDone] = true }
    suspend fun setFirstLessonReminder(enabled: Boolean, minutes: Int) = edit {
        it[Keys.firstLessonReminder] = enabled
        it[Keys.firstLessonMinutes] = minutes
    }

    suspend fun setBackpackEnabled(value: Boolean) = edit { it[Keys.backpackEnabled] = value }
    suspend fun setShowOnlyImportant(value: Boolean) = edit { it[Keys.showOnlyImportant] = value }
    suspend fun setGradeThreshold(value: Float) = edit { it[Keys.gradeThreshold] = value }
    suspend fun setDebugUnlocked(value: Boolean) = edit { it[Keys.debugUnlocked] = value }
    suspend fun setHideSubjectsInStats(value: Boolean) = edit { it[Keys.hideSubjectsInStats] = value }
    suspend fun setBellCustom(value: Boolean) = edit { it[Keys.bellCustom] = value }

    // --- Главный экран (дашборд) -------------------------------------------

    suspend fun setDashboardOrder(ids: List<String>) = edit {
        it[Keys.dashboardOrder] = ids.joinToString(",")
    }

    suspend fun setDashboardHidden(ids: List<String>) = edit {
        it[Keys.dashboardHidden] = ids.joinToString(",")
    }

    suspend fun setDashboardConfigured(value: Boolean) = edit {
        it[Keys.dashboardConfigured] = value
    }

    // --- Закреплённые уроки и уведомления ----------------------------------

    suspend fun setPinnedLessons(csv: String) = edit { it[Keys.pinnedLessons] = csv }

    /** Предметы виджета «Мои предметы»: CSV subjectGuid. */
    suspend fun setTrackedSubjects(csv: String) = edit { it[Keys.trackedSubjects] = csv }

    /** Время жизни уведомления об оценке, секунды; 0 — не скрывать автоматически. */
    suspend fun setGradeNotificationTimeout(seconds: Int) {
        edit { it[Keys.gradeNotificationTimeout] = seconds.coerceAtLeast(0) }
        WorkScheduler.scheduleGrades(context)
    }

    suspend fun setAutoUpdateCheck(value: Boolean) = edit { it[Keys.autoUpdateCheck] = value }

    suspend fun setNotificationsEnabled(value: Boolean) {
        edit { it[Keys.notificationsEnabled] = value }
        WorkScheduler.scheduleGrades(context)
    }

    suspend fun setGradeNotifyTime(hour: Int, minute: Int) {
        edit {
            it[Keys.gradeNotifyHour] = hour.coerceIn(0, 23)
            it[Keys.gradeNotifyMinute] = minute.coerceIn(0, 59)
        }
        WorkScheduler.scheduleGrades(context)
    }

    /** Запоминает, что диалог о фоновой работе уже показан пользователю. */
    suspend fun markBatteryPromptShown() = edit { it[Keys.batteryPromptShown] = true }

    /** Прислали ли уже уведомление «Итоги четверти» по этому аккаунту и периоду. */
    suspend fun resultsNotified(accountId: String, periodGuid: String): Boolean {
        val prefs = context.dataStore.data.first()
        val key = "$accountId|$periodGuid"
        return prefs[Keys.resultsNotified].orEmpty().split(',').any { it.trim() == key }
    }

    suspend fun markResultsNotified(accountId: String, periodGuid: String) = edit { prefs ->
        val key = "$accountId|$periodGuid"
        val saved = prefs[Keys.resultsNotified].orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != key }
            .toMutableList()
        saved.add(key)
        prefs[Keys.resultsNotified] = saved.takeLast(40).joinToString(",")
    }

    // --- Демо-режим ---------------------------------------------------------

    suspend fun setDemoMode(value: Boolean) = edit { it[Keys.demoMode] = value }

    suspend fun setDemoSession(prevActiveGuid: String) = edit {
        if (prevActiveGuid.isBlank()) {
            it.remove(Keys.demoPrevActive)
        } else {
            it[Keys.demoPrevActive] = AccountCrypto.encrypt(prevActiveGuid)
        }
        it.remove(Keys.legacyDemoGuid)
        it.remove(Keys.legacyDemoApikey)
        it.remove(Keys.legacyDemoSid)
        it.remove(Keys.legacyDemoSessionId)
        it[Keys.demoSeededAt] = System.currentTimeMillis()
    }

    suspend fun demoPrevActiveGuid(): String {
        val prefs = context.dataStore.data.first()
        return AccountCrypto.decrypt(prefs[Keys.demoPrevActive].orEmpty())
    }

    suspend fun clearDemoSession() = edit {
        it.remove(Keys.demoPrevActive)
        it.remove(Keys.legacyDemoGuid)
        it.remove(Keys.legacyDemoApikey)
        it.remove(Keys.legacyDemoSid)
        it.remove(Keys.legacyDemoSessionId)
        it[Keys.demoMode] = false
    }

    /** Удаляет демо-токены, сохранённые открыто предыдущими версиями. */
    suspend fun clearLegacyDemoTokens() {
        val prefs = context.dataStore.data.first()
        val hasLegacy = prefs[Keys.legacyDemoGuid] != null ||
            prefs[Keys.legacyDemoApikey] != null ||
            prefs[Keys.legacyDemoSid] != null ||
            prefs[Keys.legacyDemoSessionId] != null
        if (!hasLegacy) return
        edit {
            it.remove(Keys.legacyDemoGuid)
            it.remove(Keys.legacyDemoApikey)
            it.remove(Keys.legacyDemoSid)
            it.remove(Keys.legacyDemoSessionId)
        }
    }

    suspend fun setPin(pin: String): Boolean {
        if (pin.length != 4 || pin.any { !it.isDigit() }) return false
        val salt = PinManager.newSalt()
        val hash = PinManager.hash(pin, salt)
        edit {
            it[Keys.pinSalt] = salt
            it[Keys.pinHash] = hash
        }
        return true
    }

    suspend fun clearPin() = edit {
        it.remove(Keys.pinHash)
        it.remove(Keys.pinSalt)
        it[Keys.biometric] = false
    }

    suspend fun setDecoyPin(pin: String): Boolean {
        if (pin.length != 4 || pin.any { !it.isDigit() }) return false
        val salt = PinManager.newSalt()
        val hash = PinManager.hash(pin, salt)
        edit {
            it[Keys.decoyPinSalt] = salt
            it[Keys.decoyPinHash] = hash
        }
        return true
    }

    suspend fun clearDecoyPin() = edit {
        it.remove(Keys.decoyPinHash)
        it.remove(Keys.decoyPinSalt)
    }

    /** Проверка PIN с поддержкой ложного кода. Возвращает true для основного, false для ложного/неверного. */
    suspend fun verifyPin(pin: String): PinCheck {
        val current = current()
        return when {
            PinManager.verify(pin, current.pinSalt, current.pinHash) -> PinCheck.MAIN
            PinManager.verify(pin, current.decoyPinSalt, current.decoyPinHash) -> PinCheck.DECOY
            else -> PinCheck.WRONG
        }
    }

    suspend fun exportSettings(): Map<String, String> {
        val prefs = context.dataStore.data.first()
        return prefs.asMap().entries
            .filterNot {
                it.key.name in setOf("pin_hash", "pin_salt", "decoy_pin_hash", "decoy_pin_salt") ||
                    it.key.name.startsWith("demo_") ||
                    it.key.name.startsWith("notified_grade_")
            }
            .associate { it.key.name to it.value.toString() }
    }

    suspend fun importSettings(values: Map<String, String>) {
        val prefs = context.dataStore.data.first()
        context.dataStore.edit { edit ->
            // Новые ключи могут ещё не быть в prefs: всё равно должны
            // импортироваться из резервной копии.
            val extraKeys: Map<String, Preferences.Key<*>> = mapOf(
                Keys.newGradeHighlightEnabled.name to Keys.newGradeHighlightEnabled,
                Keys.appIconDark.name to Keys.appIconDark,
                Keys.newGradeChipBorderWidth.name to Keys.newGradeChipBorderWidth,
                Keys.newGradeCardBorderEnabled.name to Keys.newGradeCardBorderEnabled,
                Keys.newGradeCardBorderWidth.name to Keys.newGradeCardBorderWidth,
                Keys.newGradeHighlightColor.name to Keys.newGradeHighlightColor,
                Keys.newGradeCardBorderColor.name to Keys.newGradeCardBorderColor,
                Keys.autoMarkGradesRead.name to Keys.autoMarkGradesRead,
                Keys.tutorialHomeCompleted.name to Keys.tutorialHomeCompleted,
                Keys.tutorialScheduleCompleted.name to Keys.tutorialScheduleCompleted,
                Keys.tutorialGradesCompleted.name to Keys.tutorialGradesCompleted,
                Keys.tutorialDisabled.name to Keys.tutorialDisabled,
                Keys.gradeShapeId.name to Keys.gradeShapeId,
                Keys.lockShapeId.name to Keys.lockShapeId,
                Keys.widgetShapeId.name to Keys.widgetShapeId,
            )
            values.forEach { (name, raw) ->
                val key = prefs.asMap().keys.firstOrNull { it.name == name }
                    ?: extraKeys[name]
                    ?: return@forEach
                if (key.name.startsWith("pin_") || key.name.startsWith("decoy_pin") ||
                    key.name.startsWith("demo_")
                ) return@forEach
                when (key) {
                    Keys.onboarding, Keys.dynamicColor, Keys.amoled, Keys.demoMode, Keys.biometric, Keys.panicEnabled,
                    Keys.shakePanic, Keys.hideBadGrades, Keys.compactSchedule, Keys.remindHomework,
                    Keys.autoBackup, Keys.dndDuringLessons, Keys.smartTraffic, Keys.haptics,
                    Keys.coachMarksDone, Keys.firstLessonReminder, Keys.backpackEnabled,
                    Keys.showOnlyImportant, Keys.debugUnlocked, Keys.hideSubjectsInStats,
                    Keys.bellCustom, Keys.dashboardConfigured, Keys.autoUpdateCheck,
                    Keys.notificationsEnabled, Keys.batteryPromptShown,
                    Keys.newGradeHighlightEnabled, Keys.newGradeCardBorderEnabled, Keys.appIconDark,
                    Keys.autoMarkGradesRead,
                    Keys.tutorialHomeCompleted, Keys.tutorialScheduleCompleted,
                    Keys.tutorialGradesCompleted, Keys.tutorialDisabled,
                    -> raw.toBooleanOrNull()?.let { edit[key as Preferences.Key<Boolean>] = it }

                    Keys.themeMode, Keys.accentSeed, Keys.fontStyle, Keys.cornerStyle,
                    Keys.navStyle, Keys.wallpaperBlur, Keys.wallpaperDim, Keys.searchEngine,
                    Keys.remindHour, Keys.remindMinute, Keys.firstLessonMinutes,
                    Keys.gradeShape, Keys.periodKind, Keys.periodSystem, Keys.gradeNotificationTimeout,
                    Keys.gradeNotifyHour, Keys.gradeNotifyMinute,
                    Keys.newGradeHighlightColor, Keys.newGradeCardBorderColor,
                    -> raw.toIntOrNull()?.let { edit[key as Preferences.Key<Int>] = it }

                    Keys.gradeThreshold -> raw.toFloatOrNull()?.let {
                        edit[key as Preferences.Key<Float>] = it
                    }

                    Keys.newGradeChipBorderWidth, Keys.newGradeCardBorderWidth ->
                        raw.toFloatOrNull()?.let { edit[key as Preferences.Key<Float>] = it.coerceIn(1f, 4f) }

                    else -> edit[key as Preferences.Key<String>] = raw
                }
            }
        }
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }

    private fun String.toBooleanOrNull(): Boolean? = when (lowercase()) {
        "true" -> true
        "false" -> false
        else -> null
    }

    suspend fun lastNotifiedGrade(accountId: String): String {
        val key = stringPreferencesKey("notified_grade_$accountId")
        return context.dataStore.data.first()[key].orEmpty()
    }

    suspend fun markGradesNotified(accountId: String, gradeId: String) {
        val key = stringPreferencesKey("notified_grade_$accountId")
        context.dataStore.edit { it[key] = gradeId }
    }
}

enum class PinCheck { MAIN, DECOY, WRONG }
