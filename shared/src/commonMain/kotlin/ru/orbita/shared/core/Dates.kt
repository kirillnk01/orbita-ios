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

    fun mondayOf(date: LocalDate): LocalDate {
        val index = (((date.toEpochDays() + 3) % 7) + 7) % 7
        return date.minusDays(index)
    }

    fun dayIndex(date: LocalDate): Int = (((date.toEpochDays() + 3) % 7) + 7) % 7

    fun weekdayName(date: LocalDate): String = when (dayIndex(date)) {
        0 -> "Понедельник"
        1 -> "Вторник"
        2 -> "Среда"
        3 -> "Четверг"
        4 -> "Пятница"
        5 -> "Суббота"
        else -> "Воскресенье"
    }

    fun shortWeekday(date: LocalDate): String = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")[dayIndex(date)]

    fun shortWeekdayByIndex(index: Int): String = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")[index.coerceIn(0, 6)]

    fun monthNameGenitive(month: Int): String = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )[(month - 1).coerceIn(0, 11)]

    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> "Доброе утро"
        in 12..17 -> "Добрый день"
        in 18..22 -> "Добрый вечер"
        else -> "Доброй ночи"
    }
}

fun kotlinx.datetime.LocalDate.plusDays(days: Int): kotlinx.datetime.LocalDate =
    kotlinx.datetime.LocalDate.fromEpochDays(toEpochDays() + days)

fun kotlinx.datetime.LocalDate.plusDays(days: Long): kotlinx.datetime.LocalDate = plusDays(days.toInt())

fun kotlinx.datetime.LocalDate.minusDays(days: Int): kotlinx.datetime.LocalDate =
    kotlinx.datetime.LocalDate.fromEpochDays(toEpochDays() - days)

fun kotlinx.datetime.LocalDate.minusDays(days: Long): kotlinx.datetime.LocalDate = minusDays(days.toInt())
