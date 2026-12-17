package ru.orbita.shared.core

import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

object DateTools {
    fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    fun format(date: LocalDate): String {
        val d = date.dayOfMonth.toString().padStart(2, '0')
        val m = date.monthNumber.toString().padStart(2, '0')
        return "$d.$m.${date.year}"
    }

    fun todayString(): String = format(today())

    fun formatShort(date: LocalDate): String {
        val d = date.dayOfMonth.toString().padStart(2, '0')
        val m = date.monthNumber.toString().padStart(2, '0')
        return "$d.$m"
    }

    fun academicYearStart(today: LocalDate = today()): LocalDate =
        if (today.monthNumber >= 9) {
            LocalDate(today.year, 9, 1)
        } else {
            LocalDate(today.year - 1, 9, 1)
        }

    fun parseDate(value: String?): LocalDate? {
        val cleaned = value
            ?.replace('\u00A0', ' ')
            ?.trim()
            ?.substringBefore('T')
            ?.substringBefore(' ')
            ?.removeSuffix("г.")
            ?.trim()
            ?: return null
        if (cleaned.isEmpty()) return null

        val dotted = Regex("""^(\d{1,2})[.\-/](\d{1,2})[.\-/](\d{2,4})$""").matchEntire(cleaned)
        if (dotted != null) {
            val d = dotted.groupValues[1].toIntOrNull() ?: return null
            val m = dotted.groupValues[2].toIntOrNull() ?: return null
            var y = dotted.groupValues[3].toIntOrNull() ?: return null
            if (y < 100) y += if (y >= 70) 1900 else 2000
            return runCatching { LocalDate(y, m, d) }.getOrNull()
        }
        val iso = Regex("""^(\d{4})[.\-/](\d{1,2})[.\-/](\d{1,2})$""").matchEntire(cleaned)
        if (iso != null) {
            val y = iso.groupValues[1].toIntOrNull() ?: return null
            val m = iso.groupValues[2].toIntOrNull() ?: return null
            val d = iso.groupValues[3].toIntOrNull() ?: return null
            return runCatching { LocalDate(y, m, d) }.getOrNull()
        }
        return null
    }

    fun daysBetween(from: LocalDate, to: LocalDate): Long = (from.toEpochDays() - to.toEpochDays()).toLong()
}
