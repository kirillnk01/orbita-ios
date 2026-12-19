package ru.csho.diary.domain.model

import kotlinx.datetime.LocalDate
import ru.csho.diary.core.DateTools

object PeriodKind {
    const val QUARTER = 0
    const val SEMESTER = 1
    const val YEAR = 2
    const val ALL = -1
}

fun Period.kind(): Int = when (gradeTypeGuid.trim()) {
    "1", "2", "3", "4" -> PeriodKind.QUARTER
    "5", "6" -> PeriodKind.SEMESTER
    else -> {
        val lower = name.lowercase()
        when {
            lower.contains("полугод") -> PeriodKind.SEMESTER
            lower.contains("год") -> PeriodKind.YEAR
            lower.contains("тримест") -> PeriodKind.QUARTER
            lower.contains("четверт") -> PeriodKind.QUARTER
            else -> PeriodKind.QUARTER
        }
    }
}

fun List<Period>.groupTitle(kind: Int): String = when (kind) {
    PeriodKind.SEMESTER -> "Полугодия"
    PeriodKind.YEAR -> "Год"
    else -> if (any { it.name.contains("тримест", ignoreCase = true) }) "Триместры" else "Четверти"
}

/** Номер учебного периода из названия: «Вторая четверть» → 2, «II четв.» → 2. */
private fun ordinalNumber(text: String): Int? {
    val lower = text.lowercase().replace('ё', 'е')
    val tokens = lower.split(Regex("[^a-zа-я0-9]+")).filter { it.isNotBlank() }
    val roman = mapOf("i" to 1, "ii" to 2, "iii" to 3, "iv" to 4, "v" to 5, "vi" to 6)
    for (token in tokens) {
        token.toIntOrNull()?.let { if (it in 1..6) return it }
        roman[token]?.let { return it }
        when {
            token.startsWith("перв") -> return 1
            token.startsWith("втор") -> return 2
            token.startsWith("трет") -> return 3
            token.startsWith("четверт") && !token.startsWith("четверть") -> return 4
            token.startsWith("пят") -> return 5
            token.startsWith("шест") -> return 6
        }
    }
    return null
}

private fun periodUnit(name: String, kind: Int): String {
    val lower = name.lowercase()
    return when {
        lower.contains("полугод") || kind == PeriodKind.SEMESTER -> "semester"
        lower.contains("тримест") -> "trimester"
        lower.contains("четверт") || lower.contains("четь") || kind == PeriodKind.QUARTER -> "quarter"
        else -> "other"
    }
}

fun Period.shortTitle(): String {
    val clean = name.trim()
    if (clean.isEmpty()) return "Период"
    val n = ordinalNumber(clean)
    if (n != null) {
        return when (periodUnit(clean, kind())) {
            "semester" -> "$n полуг."
            "trimester" -> "$n трим."
            "quarter" -> "$n четв."
            else -> "$n период"
        }
    }
    if (clean.length <= 14) return clean
    return clean
        .replace("четверть", "четв.", ignoreCase = true)
        .replace("четь.", "четв.", ignoreCase = true)
        .replace("полугодие", "полугод.", ignoreCase = true)
}

/** Полное название периода: «2-я четверть», «1-е полугодие». */
fun Period.displayName(): String {
    val clean = name.trim()
    if (clean.isEmpty()) return "Период"
    val n = ordinalNumber(clean)
    if (n != null) {
        return when (periodUnit(clean, kind())) {
            "semester" -> "$n-е полугодие"
            "trimester" -> "$n-й триместр"
            "quarter" -> "$n-я четверть"
            else -> clean
        }
    }
    return clean
}

/** Винительный падеж для подписи «Средний балл за …». */
fun Period.accusativeName(): String {
    val clean = name.trim()
    if (clean.isEmpty()) return "за период"
    val n = ordinalNumber(clean)
    if (n != null) {
        return when (periodUnit(clean, kind())) {
            "semester" -> "за $n-е полугодие"
            "trimester" -> "за $n-й триместр"
            "quarter" -> "за $n-ю четверть"
            else -> "за $clean"
        }
    }
    return "за $clean"
}

fun Period.contains(date: LocalDate): Boolean {
    val begin = DateTools.parseDate(dateBegin) ?: return false
    val end = DateTools.parseDate(dateEnd) ?: return false
    return date >= begin && date <= end
}

fun List<Period>.orderedPeriods(): List<Period> = sortedWith(
    compareBy<Period>(
        { it.kind() },
        { DateTools.parseDate(it.dateBegin)?.toEpochDays() ?: Int.MAX_VALUE },
        { it.name.lowercase() },
    ),
)

data class PeriodGroup(
    val kind: Int,
    val title: String,
    val periods: List<Period>,
)

fun List<Period>.periodGroups(): List<PeriodGroup> {
    val ordered = orderedPeriods()
    return listOf(PeriodKind.QUARTER, PeriodKind.SEMESTER, PeriodKind.YEAR).mapNotNull { kind ->
        val items = ordered.filter { it.kind() == kind }
        if (items.isEmpty()) null
        else PeriodGroup(kind = kind, title = ordered.groupTitle(kind), periods = items)
    }
}
