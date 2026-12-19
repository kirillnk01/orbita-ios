package ru.csho.diary.domain

import kotlinx.datetime.LocalDate
import ru.csho.diary.core.DateTools
import ru.csho.diary.core.minusDays
import ru.csho.diary.core.plusDays
import ru.csho.diary.domain.model.Period

data class HolidayRange(
    val name: String,
    val start: LocalDate,
    val end: LocalDate,
) {
    fun contains(date: LocalDate): Boolean = date >= start && date <= end
    fun daysUntil(date: LocalDate): Long = (start.toEpochDays() - date.toEpochDays()).toLong()
    fun daysLeft(date: LocalDate): Long = (end.toEpochDays() - date.toEpochDays()).toLong()
}

data class HolidayInfo(
    val range: HolidayRange,
    val active: Boolean,
    val days: Long,
)

object HolidayCalculator {
    fun standard(academicYearStart: Int): List<HolidayRange> = listOf(
        HolidayRange("Осенние каникулы", LocalDate(academicYearStart, 10, 26), LocalDate(academicYearStart, 11, 4)),
        HolidayRange("Зимние каникулы", LocalDate(academicYearStart, 12, 28), LocalDate(academicYearStart + 1, 1, 9)),
        HolidayRange("Весенние каникулы", LocalDate(academicYearStart + 1, 3, 23), LocalDate(academicYearStart + 1, 3, 31)),
        HolidayRange("Летние каникулы", LocalDate(academicYearStart + 1, 6, 1), LocalDate(academicYearStart + 1, 8, 31)),
    )

    fun fromPeriods(periods: List<Period>): List<HolidayRange> {
        val parsed = periods.mapNotNull { period ->
            val start = DateTools.parseDate(period.dateBegin) ?: return@mapNotNull null
            val end = DateTools.parseDate(period.dateEnd) ?: return@mapNotNull null
            if (end < start) null else start to end
        }.distinct().sortedBy { it.first }

        return parsed.zipWithNext().mapNotNull { (current, next) ->
            val gapStart = current.second.plusDays(1)
            val gapEnd = next.first.minusDays(1)
            if ((gapEnd.toEpochDays() - gapStart.toEpochDays()) < 3) {
                null
            } else {
                HolidayRange(nameFor(gapStart), gapStart, gapEnd)
            }
        }
    }

    fun ranges(
        periods: List<Period>,
        today: LocalDate,
        customStart: LocalDate?,
        customName: String,
    ): List<HolidayRange> {
        val year = academicYearStart(today)
        val automatic = fromPeriods(periods)
            .ifEmpty { standard(year) + standard(year + 1) }
            .sortedBy { it.start }

        val custom = customStart?.let {
            HolidayRange(
                name = customName.ifBlank { "Каникулы" },
                start = it,
                end = it.plusDays(7),
            )
        }
        return (listOfNotNull(custom) + automatic)
            .distinctBy { it.start }
            .sortedBy { it.start }
    }

    fun currentOrNext(today: LocalDate, ranges: List<HolidayRange>): HolidayInfo? {
        ranges.firstOrNull { it.contains(today) }?.let { active ->
            return HolidayInfo(active, active = true, days = active.daysLeft(today))
        }
        val next = ranges
            .filter { it.start > today }
            .minByOrNull { it.start }
            ?: return null
        return HolidayInfo(next, active = false, days = next.daysUntil(today))
    }

    fun academicYearStart(today: LocalDate): Int =
        if (today.monthNumber >= 9) today.year else today.year - 1

    private fun nameFor(date: LocalDate): String = when (date.monthNumber) {
        10, 11 -> "Осенние каникулы"
        12, 1 -> "Зимние каникулы"
        3, 4 -> "Весенние каникулы"
        6, 7, 8 -> "Летние каникулы"
        else -> "Каникулы"
    }
}
