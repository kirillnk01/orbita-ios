package ru.csho.diary.domain.model

import ru.csho.diary.core.DateTools
import java.time.LocalDate

/**
 * Тип учебного периода. Портал отдаёт четверти, триместры, полугодия и год
 * одним плоским списком `allperiods`, а признак типа лежит в `GRADE_TYPE_GUID`.
 *
 * Официальное приложение трактует значения так:
 * 1..4 — четверти, 5..6 — полугодия, всё остальное — год. Дополнительно
 * страхуемся по названию периода: в разных школах GUID может быть uuid.
 */
object PeriodKind {
    const val QUARTER = 0
    const val SEMESTER = 1
    const val YEAR = 2

    const val ALL = -1
}
object PeriodSystem {
    /** Четверти и полугодия. */
    const val QUARTER = 0
    /** Триместры. */
    const val TRIMESTER = 1

    fun title(value: Int): String =
        if (value == TRIMESTER) "Триместры" else "Четверти и полугодия"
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
            // Неизвестный формат: считаем учебным периодом, а не годом,
            // иначе четверти перестанут фильтроваться.
            else -> PeriodKind.QUARTER
        }
    }
}

/** Человеческое название группы периодов для переключателя. */
fun List<Period>.groupTitle(kind: Int): String = when (kind) {
    PeriodKind.SEMESTER -> "Полугодия"
    PeriodKind.YEAR -> "Год"
    else -> if (any { it.name.contains("тримест", ignoreCase = true) }) "Триместры" else "Четверти"
}

/** Короткое имя периода для чипа: «I четверть», «1 триместр», «Год». */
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
    return !date.isBefore(begin) && !date.isAfter(end)
}

/** Периоды в стабильном порядке: сначала четверти/триместры, затем полугодия, затем год. */
fun List<Period>.orderedPeriods(): List<Period> {
    val comparator = compareBy<Period>(
        { it.kind() },
        { DateTools.parseDate(it.dateBegin) ?: LocalDate.MAX },
        { it.name.lowercase() },
    )
    val ordered = sortedWith(comparator)
    if (ordered.any { it.kind() == PeriodKind.SEMESTER }) return ordered
    // Портал часто отдаёт только четверти/триместры и год. Полугодия
    // достраиваем сами: первая половина периодов и вторая половина.
    val units = ordered.filter { it.kind() == PeriodKind.QUARTER }
    if (units.size < 2) return ordered
    val split = (units.size + 1) / 2
    val halves = listOf(units.take(split), units.drop(split)).filter { it.isNotEmpty() }
    val derived = halves.mapIndexed { index, list ->
        val begin = list.minByOrNull { DateTools.parseDate(it.dateBegin) ?: LocalDate.MAX }!!
        val end = list.maxByOrNull { DateTools.parseDate(it.dateEnd) ?: LocalDate.MIN }!!
        Period(
            sysGuid = "derived-semester-${index + 1}",
            periodGuid = "derived-semester-${index + 1}",
            name = "${index + 1} полугодие",
            dateBegin = begin.dateBegin,
            dateEnd = end.dateEnd,
            gradeTypeGuid = if (index == 0) "5" else "6",
        )
    }
    return (ordered + derived).sortedWith(comparator)
}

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
