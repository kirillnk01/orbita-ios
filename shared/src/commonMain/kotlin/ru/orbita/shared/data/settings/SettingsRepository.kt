package ru.orbita.shared.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import ru.orbita.shared.core.AppConfig
import ru.orbita.shared.data.secure.SecureKeys
import ru.orbita.shared.data.secure.SecureStorage
import ru.orbita.shared.data.secure.createSecureStorage
import ru.orbita.shared.domain.model.AppSettings
import ru.orbita.shared.platform.platformSettingsPath
import kotlin.random.Random


class SettingsRepository(
    private val storage: SecureStorage = createSecureStorage(),
) {
    private object Keys {
        val onboarding = booleanPreferencesKey("onboarding_done")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val amoled = booleanPreferencesKey("amoled")
        val themeMode = intPreferencesKey("theme_mode")
        val accentSeed = intPreferencesKey("accent_seed")
        val fontStyle = intPreferencesKey("font_style")
        val cornerStyle = intPreferencesKey("corner_style")
        val navStyle = intPreferencesKey("nav_style")
        val gradeShape = intPreferencesKey("grade_shape")
        val subjectSort = intPreferencesKey("subject_sort")
        val newGradeChipBorderEnabled = booleanPreferencesKey("new_grade_chip_border_enabled")
        val newGradeChipBorderWidth = floatPreferencesKey("new_grade_chip_border_width_dp")
        val newGradeCardBorderEnabled = booleanPreferencesKey("new_grade_card_border_enabled")
        val newGradeCardBorderWidth = floatPreferencesKey("new_grade_card_border_width_dp")
        val uiScale = intPreferencesKey("ui_scale")
        val periodKind = intPreferencesKey("selected_period_type")
        val periodSysGuid = stringPreferencesKey("selected_period_guid")
        val wallpaper = stringPreferencesKey("wallpaper_uri")
        val wallpaperBlur = intPreferencesKey("wallpaper_blur")
        val wallpaperDim = intPreferencesKey("wallpaper_dim")
        val avatarPath = stringPreferencesKey("avatar_path")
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
        val dashboardOrder = stringPreferencesKey("dashboard_order")
        val dashboardHidden = stringPreferencesKey("dashboard_hidden")
        val dashboardConfigured = booleanPreferencesKey("dashboard_configured")
        val pinnedLessons = stringPreferencesKey("pinned_lessons")
        val trackedSubjects = stringPreferencesKey("tracked_subjects")
        val gradeNotificationTimeout = intPreferencesKey("grade_notification_timeout")
        val autoUpdateCheck = booleanPreferencesKey("auto_update_check")
        val showPeriodAverages = booleanPreferencesKey("show_period_averages")
        val notificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val gradeNotifyHour = intPreferencesKey("grade_notify_hour")
        val gradeNotifyMinute = intPreferencesKey("grade_notify_minute")
        val resultsNotified = stringPreferencesKey("results_notified")
        val batteryPromptShown = booleanPreferencesKey("battery_prompt_shown")
        val demoMode = booleanPreferencesKey("demo_mode")
        val demoSeededAt = longPreferencesKey("demo_seeded_at")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
        scope = scope,
        produceFile = { platformSettingsPath().toPath() },
    )

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            onboardingDone = prefs[Keys.onboarding] ?: false,
            dynamicColor = prefs[Keys.dynamicColor] ?: false,
            amoled = prefs[Keys.amoled] ?: false,
            themeMode = prefs[Keys.themeMode] ?: 0,
            accentSeed = prefs[Keys.accentSeed] ?: 0xFFB57BFF.toInt(),
            fontStyle = prefs[Keys.fontStyle] ?: 0,
            cornerStyle = prefs[Keys.cornerStyle] ?: 2,
            navStyle = prefs[Keys.navStyle] ?: 0,
            gradeShape = prefs[Keys.gradeShape] ?: 2,
            subjectSort = prefs[Keys.subjectSort] ?: 1,
            newGradeChipBorderEnabled = prefs[Keys.newGradeChipBorderEnabled] ?: false,
            newGradeChipBorderWidthDp = prefs[Keys.newGradeChipBorderWidth] ?: 2f,
            newGradeCardBorderEnabled = prefs[Keys.newGradeCardBorderEnabled] ?: false,
            newGradeCardBorderWidthDp = prefs[Keys.newGradeCardBorderWidth] ?: 2f,
            uiScale = prefs[Keys.uiScale] ?: 1,
            periodKind = prefs[Keys.periodKind] ?: 0,
            periodSysGuid = prefs[Keys.periodSysGuid] ?: "",
            wallpaperUri = prefs[Keys.wallpaper] ?: "",
            wallpaperBlur = prefs[Keys.wallpaperBlur] ?: 12,
            wallpaperDim = prefs[Keys.wallpaperDim] ?: 20,
            avatarPath = prefs[Keys.avatarPath] ?: "",
            pinHash = storage.get(SecureKeys.PIN_HASH).orEmpty(),
            pinSalt = storage.get(SecureKeys.PIN_SALT).orEmpty(),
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
            dashboardOrder = prefs[Keys.dashboardOrder] ?: "",
            dashboardHidden = prefs[Keys.dashboardHidden] ?: "",
            dashboardConfigured = prefs[Keys.dashboardConfigured] ?: false,
            pinnedLessons = prefs[Keys.pinnedLessons] ?: "",
            trackedSubjects = prefs[Keys.trackedSubjects] ?: "",
            gradeNotificationTimeoutSec = prefs[Keys.gradeNotificationTimeout] ?: 30,
            autoUpdateCheck = prefs[Keys.autoUpdateCheck] ?: true,
            showPeriodAverages = prefs[Keys.showPeriodAverages] ?: true,
            notificationsEnabled = prefs[Keys.notificationsEnabled] ?: true,
            gradeNotifyHour = prefs[Keys.gradeNotifyHour] ?: 8,
            gradeNotifyMinute = prefs[Keys.gradeNotifyMinute] ?: 0,
            batteryPromptShown = prefs[Keys.batteryPromptShown] ?: false,
            demoMode = prefs[Keys.demoMode] ?: false,
            demoSeededAt = prefs[Keys.demoSeededAt] ?: 0L,
        )
    }

    suspend fun current(): AppSettings = settings.first()
    suspend fun completeOnboarding() = dataStore.edit { it[Keys.onboarding] = true }
    suspend fun setOnboarding(done: Boolean) = dataStore.edit { it[Keys.onboarding] = done }
    suspend fun setNotificationsEnabled(value: Boolean) = dataStore.edit { it[Keys.notificationsEnabled] = value }
    suspend fun setBiometricEnabled(value: Boolean) = dataStore.edit { it[Keys.biometric] = value }
    suspend fun setThemeMode(value: Int) = dataStore.edit { it[Keys.themeMode] = value }
    suspend fun setAccent(value: Int) = dataStore.edit { it[Keys.accentSeed] = value }
    suspend fun setAmoled(value: Boolean) = dataStore.edit { it[Keys.amoled] = value }
    suspend fun setDynamicColor(value: Boolean) = dataStore.edit { it[Keys.dynamicColor] = value }
    suspend fun setCornerStyle(value: Int) = dataStore.edit { it[Keys.cornerStyle] = value }
    suspend fun setGradeShape(value: Int) = dataStore.edit { it[Keys.gradeShape] = value }
    suspend fun setSubjectSort(value: Int) = dataStore.edit { it[Keys.subjectSort] = value }
    suspend fun setNewGradeChipBorderEnabled(value: Boolean) = dataStore.edit { it[Keys.newGradeChipBorderEnabled] = value }
    suspend fun setNewGradeChipBorderWidth(value: Float) = dataStore.edit {
        it[Keys.newGradeChipBorderWidth] = value.coerceIn(1f, 4f)
    }
    suspend fun setNewGradeCardBorderEnabled(value: Boolean) = dataStore.edit { it[Keys.newGradeCardBorderEnabled] = value }
    suspend fun setNewGradeCardBorderWidth(value: Float) = dataStore.edit {
        it[Keys.newGradeCardBorderWidth] = value.coerceIn(1f, 4f)
    }
    suspend fun setUiScale(value: Int) = dataStore.edit { it[Keys.uiScale] = value }
    suspend fun setFont(value: Int) = dataStore.edit { it[Keys.fontStyle] = value }
    suspend fun setWallpaper(uri: String, blur: Int = 12, dim: Int = 20) = dataStore.edit {
        it[Keys.wallpaper] = uri
        it[Keys.wallpaperBlur] = blur
        it[Keys.wallpaperDim] = dim
    }
    suspend fun setGradeNotifyTime(hour: Int, minute: Int) = dataStore.edit {
        it[Keys.gradeNotifyHour] = hour.coerceIn(0, 23)
        it[Keys.gradeNotifyMinute] = minute.coerceIn(0, 59)
    }
    suspend fun setBiometric(value: Boolean) = dataStore.edit { it[Keys.biometric] = value }
    suspend fun setHideBadGrades(value: Boolean) = dataStore.edit { it[Keys.hideBadGrades] = value }
    suspend fun setPinnedLessons(value: String) = dataStore.edit { it[Keys.pinnedLessons] = value }
    suspend fun setDemoMode(value: Boolean) = dataStore.edit {
        it[Keys.demoMode] = value
        if (value) it[Keys.demoSeededAt] = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
    }
    suspend fun setReminder(hour: Int, minute: Int, enabled: Boolean) = dataStore.edit {
        it[Keys.remindHomework] = enabled
        it[Keys.remindHour] = hour
        it[Keys.remindMinute] = minute
    }

    suspend fun setPin(pin: String) {
        val salt = Random(ClockMillis()).nextBytes(16).toByteString().hex()
        storage.put(SecureKeys.PIN_SALT, salt)
        storage.put(SecureKeys.PIN_HASH, hashPin(pin, salt))
    }

    suspend fun clearPin() {
        storage.remove(SecureKeys.PIN_HASH)
        storage.remove(SecureKeys.PIN_SALT)
    }

    suspend fun checkPin(pin: String): Boolean {
        val hash = storage.get(SecureKeys.PIN_HASH).orEmpty()
        val salt = storage.get(SecureKeys.PIN_SALT).orEmpty()
        if (hash.isBlank() || salt.isBlank()) return false
        return hashPin(pin, salt) == hash
    }

    private fun hashPin(pin: String, salt: String): String = hashPinValue(pin, salt)

    private fun ClockMillis(): Int = kotlin.random.Random.nextInt(1, Int.MAX_VALUE)

    suspend fun exportSettings(): Map<String, String> {
        val prefs = dataStore.data.first()
        return prefs.asMap().entries.associate { (key, value) -> key.name to value.toString() }
    }
}


fun hashPinValue(pin: String, salt: String): String =
    (salt + ":" + pin).encodeUtf8().sha256().hex()

fun pinMatches(pin: String, hash: String, salt: String): Boolean =
    hash.isNotBlank() && salt.isNotBlank() && hashPinValue(pin, salt) == hash
