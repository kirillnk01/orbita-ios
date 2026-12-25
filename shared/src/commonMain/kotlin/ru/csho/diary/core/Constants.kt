package ru.csho.diary.core

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

object DemoConfig {
    const val GUID = "demo-student-001"
    const val APIKEY = "demo-apikey"
    const val SID = "demo-sid"
    const val SESSION_ID = "demo-session"
    const val NAME = "Демин Алексей Сергеевич"
    const val GRADE = "8 А"
    const val SCHOOL = "Демо-школа"
    const val SCHOOL_GUID = "demo-school"
    const val PREFIX = "demo-"
    const val ASSET = "demo/seed.json"
}

object AppConfig {
    const val BASE_URL = "https://mp.edu.orb.ru/api/v2/"
    const val NEWS_BASE_URL = "https://edu.orb.ru/api/"
    const val ESIA_START_URL = "https://edu.orb.ru/auth/rsaag/redirect/?returnTo=https://edu.orb.ru"
    const val ESIA_FALLBACK_URL = "https://edu.orb.ru/auth/rsaag/redirect-mobile"
    const val ESIA_HOST = "edu.orb.ru"
    const val DASHBOARD_HOST = "mp.edu.orb.ru"
    const val PUBLIC_API_KEY = "f1xp2e0i9qb4p0dfx1p2z8tvaonc"
    const val ALT_API_KEY = "gqhy671nmn3478fhsdjf4f09f45sf4fg4lf842d1"
    const val APP_LABEL = "Орбита"
    const val APP_FULL_NAME = "Электронный дневник"
    const val PRIVACY_URL = "https://chso.kirillnk.cc.cd/privacy.html"
    const val SUPPORT_URL = "https://github.com/kirillnk01/csho/issues"
    const val USER_AGENT = "Orbita/36.15.02 (iOS; offline-first)"
    const val CONNECT_TIMEOUT_SECONDS = 8L
    const val CONNECT_TIMEOUT_MS = 8000L
    const val READ_TIMEOUT_SECONDS = 10L
    const val READ_TIMEOUT_MS = 10000L
    const val MAX_RETRIES = 2
    const val DB_NAME = "orbita.db"
    const val SETTINGS_NAME = "orbita_settings"
    const val ACCOUNT_STORE = "csho_accounts"
    const val BACKUP_FOLDER = "backups"
    const val NOTIFICATION_CHANNEL_GRADES = "grades"
    const val NOTIFICATION_CHANNEL_GRADES_V2 = "grades_v2"
    const val NOTIFICATION_GROUP_GRADES = "csho.grades"
    const val NOTIFICATION_CHANNEL_HOMEWORK = "homework"
    const val NOTIFICATION_CHANNEL_SCHEDULE = "schedule"
    const val NOTIFICATION_CHANNEL_REMINDERS = "reminders"
    const val GRADE_NOTIFY_WINDOW_DAYS = 7L
    const val ALLOWED_ESIA_DOMAINS = "orb.ru,gosuslugi.ru,gu-st.ru"
    const val WORK_GRADES = "csho-grades"
    const val WORK_HOMEWORK = "csho-homework"
    const val WORK_SCHEDULE = "csho-schedule"
    const val WORK_RESULTS = "csho-results"
    const val WORK_BACKUP = "csho-backup"
    const val ANNOUNCEMENT_DOC_URL =
        "https://docs.google.com/document/d/1bZDNh_XFElbTR2KX4RGNJ1czhL1E2E-N8hveiXENXa0/edit?tab=t.0"
}

object DateTools {
    private val isoDateRegex = Regex("""(\d{4})[.\-/](\d{1,2})[.\-/](\d{1,2})""")
    private val dottedDateRegex = Regex("""(\d{1,2})[.\-/](\d{1,2})[.\-/](\d{2,4})""")

    fun today(): LocalDate {
        val tz = TimeZone.currentSystemDefault()
        val now = Clock.System.now().toLocalDateTime(tz)
        return LocalDate(now.year, now.monthNumber, now.dayOfMonth)
    }

    fun todayString(): String = format(today())

    fun format(date: LocalDate): String {
        val d = date.dayOfMonth.toString().padStart(2, '0')
        val m = date.monthNumber.toString().padStart(2, '0')
        return "$d.$m.${date.year}"
    }

    fun formatShort(date: LocalDate): String {
        val d = date.dayOfMonth.toString().padStart(2, '0')
        val m = date.monthNumber.toString().padStart(2, '0')
        return "$d.$m"
    }

    fun academicYearStart(today: LocalDate = today()): LocalDate =
        if (today.monthNumber >= 9) LocalDate(today.year, 9, 1) else LocalDate(today.year - 1, 9, 1)

    fun academicYearEnd(today: LocalDate = today()): LocalDate =
        LocalDate(academicYearStart(today).year + 1, 5, 31)

    fun parseDate(value: String?): LocalDate? {
        val cleaned = value
            ?.replace('\u00A0', ' ')
            ?.trim()
            ?.substringBefore('T')
            ?.substringBefore(' ')
            ?.trim()
            ?.removeSuffix("г.")
            ?.trimEnd('.', ',', ';')
            ?.removeSuffix("г")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return null
        isoDateRegex.matchEntire(cleaned)?.let { match ->
            return safeDate(
                match.groupValues[1].toIntOrNull() ?: return@let,
                match.groupValues[2].toIntOrNull() ?: return@let,
                match.groupValues[3].toIntOrNull() ?: return@let,
            )
        }
        dottedDateRegex.matchEntire(cleaned)?.let { match ->
            val rawYear = match.groupValues[3].toIntOrNull() ?: return@let
            val year = if (rawYear < 100) (if (rawYear >= 70) 1900 + rawYear else 2000 + rawYear) else rawYear
            return safeDate(
                year,
                match.groupValues[2].toIntOrNull() ?: return@let,
                match.groupValues[1].toIntOrNull() ?: return@let,
            )
        }
        isoDateRegex.find(cleaned)?.let { match ->
            safeDate(
                match.groupValues[1].toIntOrNull() ?: return@let,
                match.groupValues[2].toIntOrNull() ?: return@let,
                match.groupValues[3].toIntOrNull() ?: return@let,
            )?.let { return it }
        }
        dottedDateRegex.find(cleaned)?.let { match ->
            val rawYear = match.groupValues[3].toIntOrNull() ?: return@let
            val year = if (rawYear < 100) (if (rawYear >= 70) 1900 + rawYear else 2000 + rawYear) else rawYear
            safeDate(
                year,
                match.groupValues[2].toIntOrNull() ?: return@let,
                match.groupValues[1].toIntOrNull() ?: return@let,
            )?.let { return it }
        }
        return null
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? =
        runCatching { LocalDate(year, month, day) }.getOrNull()

    fun inRange(value: String?, from: LocalDate?, to: LocalDate?): Boolean {
        if (from == null || to == null) return true
        val date = parseDate(value) ?: return true
        return date >= from && date <= to
    }

    fun parseIso(value: String?): LocalDate? = try {
        if (value.isNullOrBlank()) null else LocalDate.parse(value)
    } catch (_: Exception) {
        null
    }

    fun parseTime(value: String?): LocalTime? = try {
        if (value.isNullOrBlank()) null else LocalTime.parse(value.trim().take(5))
    } catch (_: Exception) {
        null
    }

    fun dayOfWeekIndex(date: LocalDate): Int = date.dayOfWeek.ordinal

    fun tomorrow(): LocalDate = LocalDate.fromEpochDays(today().toEpochDays() + 1)

    fun daysBetween(from: LocalDate, to: LocalDate): Long =
        (to.toEpochDays() - from.toEpochDays()).toLong()

    fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    fun humanDateTime(millis: Long): String {
        if (millis <= 0L) return "никогда"
        val dt: LocalDateTime = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
        return "${dt.dayOfMonth.toString().padStart(2, '0')}.${dt.monthNumber.toString().padStart(2, '0')}.${dt.year} " +
            "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
    }

    fun humanTime(millis: Long): String {
        if (millis <= 0L) return "—"
        val dt = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
        return "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
    }

    fun weekdayName(date: LocalDate): String = when (date.dayOfWeek.ordinal) {
        0 -> "Понедельник"
        1 -> "Вторник"
        2 -> "Среда"
        3 -> "Четверг"
        4 -> "Пятница"
        5 -> "Суббота"
        else -> "Воскресенье"
    }

    fun shortWeekday(date: LocalDate): String =
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")[date.dayOfWeek.ordinal.coerceIn(0, 6)]

    fun monthName(month: Int): String = listOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
    )[(month - 1).coerceIn(0, 11)]

    fun monthNameGenitive(month: Int): String = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )[(month - 1).coerceIn(0, 11)]

    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> "Доброе утро"
        in 12..16 -> "Добрый день"
        in 17..22 -> "Добрый вечер"
        else -> "Доброй ночи"
    }
}

fun LocalDate.plusDays(days: Int): LocalDate = LocalDate.fromEpochDays(toEpochDays() + days)
fun LocalDate.plusDays(days: Long): LocalDate = plusDays(days.toInt())
fun LocalDate.minusDays(days: Int): LocalDate = LocalDate.fromEpochDays(toEpochDays() - days)
fun LocalDate.minusDays(days: Long): LocalDate = minusDays(days.toInt())
fun LocalDate.plusYears(years: Int): LocalDate = LocalDate(year + years, monthNumber, dayOfMonth)

object FormatTools {
    fun number(value: Double, digits: Int = 2): String {
        val factor = when (digits) { 1 -> 10.0; 2 -> 100.0; 3 -> 1000.0; else -> 100.0 }
        val rounded = (value * factor).roundToInt() / factor
        val whole = rounded.toInt()
        val frac = ((rounded - whole) * factor).roundToInt()
        return "$whole.${frac.toString().padStart(digits, '0')}"
    }

    fun markValue(raw: String): Int = raw.trim().toIntOrNull() ?: 0

    fun plural(number: Int, one: String, few: String, many: String): String {
        val mod100 = number % 100
        val mod10 = number % 10
        return when {
            mod100 in 11..14 -> many
            mod10 == 1 -> one
            mod10 in 2..4 -> few
            else -> many
        }
    }
}
