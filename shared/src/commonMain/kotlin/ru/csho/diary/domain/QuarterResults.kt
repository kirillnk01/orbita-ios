package ru.csho.diary.domain

import kotlinx.datetime.LocalDate
import ru.csho.diary.core.DateTools
import ru.csho.diary.core.minusDays
import ru.csho.diary.core.plusDays
import ru.csho.diary.domain.model.Period
import ru.csho.diary.domain.model.PeriodKind
import ru.csho.diary.domain.model.kind

data class QuarterResultsInfo(
    val period: Period,
    val title: String,
    val text: String,
    val url: String,
)

object QuarterResults {
    const val LEAD_DAYS = 3L
    const val TAIL_DAYS = 14L
    const val URL = "chso://tabel"

    fun current(periods: List<Period>, today: LocalDate = DateTools.today()): QuarterResultsInfo? {
        val active = periods
            .filter { it.kind() == PeriodKind.QUARTER }
            .mapNotNull { period ->
                val start = DateTools.parseDate(period.dateBegin) ?: return@mapNotNull null
                val end = DateTools.parseDate(period.dateEnd) ?: return@mapNotNull null
                if (end < start) return@mapNotNull null
                if (today < end.minusDays(LEAD_DAYS)) return@mapNotNull null
                if (today > end.plusDays(TAIL_DAYS)) return@mapNotNull null
                period to end
            }
            .sortedBy { it.second }
            .lastOrNull()
            ?: return null
        val period = active.first
        val trimester = period.name.contains("тримест", ignoreCase = true)
        val name = period.name.trim().ifBlank { if (trimester) "триместр" else "четверть" }
        return QuarterResultsInfo(
            period = period,
            title = if (trimester) "Итоги триместра готовы" else "Итоги четверти готовы",
            text = "Итоги ${if (trimester) "триместра" else "четверти"} ($name) готовы — откройте табель.",
            url = URL,
        )
    }
}
