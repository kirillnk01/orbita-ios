package ru.csho.diary.domain

import ru.csho.diary.core.DateTools
import ru.csho.diary.domain.model.Grade
import ru.csho.diary.domain.model.Period
import ru.csho.diary.domain.model.PeriodKind
import ru.csho.diary.domain.model.PeriodTotal
import ru.csho.diary.domain.model.Subject
import ru.csho.diary.domain.model.displayName
import ru.csho.diary.domain.model.kind
import ru.csho.diary.domain.model.shortTitle
import kotlinx.datetime.LocalDate
import kotlin.math.ceil

/** Режим генератора табеля: конкретная четверть, полугодие или весь год. */
enum class ReportCardMode(val label: String) {
    QUARTER("Четверть"),
    SEMESTER("Полугодие"),
    ALL("Весь"),
}

/** Формат итоговой картинки. AUTO — высота подстраивается под число предметов. */
enum class ReportCardAspect(val label: String, val widthRatio: Float, val heightRatio: Float) {
    AUTO("Авто (По высоте)", 0f, 0f),
    STORY("9:16 (Сторис)", 9f, 16f),
    POST("4:5 (Пост)", 4f, 5f),
    SQUARE("1:1 (Квадрат)", 1f, 1f);

    val fixed: Boolean get() = widthRatio > 0f && heightRatio > 0f
}

/** Оформление карточки табеля. */
enum class ReportCardStyle(val label: String) {
    APP("Тема приложения (Material You)"),
    LIGHT("Светлая"),
    DARK("Тёмная"),
}

data class ReportPeriodOption(
    val id: String,
    /** Короткая подпись для чипа и колонки: «1 четв.», «2 полуг.», «Год». */
    val label: String,
    /** Полное название периода: «2-я четверть», «1-е полугодие». */
    val title: String,
    val kind: Int,
    val dateBegin: String,
    val dateEnd: String,
    val periodGuid: String = "",
    val periodName: String = "",
    val isYear: Boolean = false,
)

data class ReportCardSourceSubject(
    val name: String,
    val grades: List<Grade>,
)

data class ReportCardRow(
    val name: String,
    val marks: List<Int?>,
    val finalMark: Int?,
    val average: Double,
)

data class ReportCardTable(
    val periodLabel: String,
    val columns: List<String>,
    val rows: List<ReportCardRow>,
    val overallAverage: Double,
    val badge: String?,
)

/**
 * Сборка данных табеля без привязки к Android: дедупликация предметов,
 * расчёт итоговых оценок по периодам, среднего балла и бейджа.
 */
object ReportCardBuilder {
    const val FOOTER = "Сформировано в Орбите • Электронный дневник"

    /** Нормализованный ключ предмета для строгой дедупликации. */
    fun normalizeSubjectKey(name: String): String =
        name.trim().lowercase().replace(Regex("\\s+"), " ")

    /**
     * Строгая дедупликация по нормализованному названию предмета.
     * Повторные элементы объединяются через [merge] в один.
     */
    fun <T> dedupeBySubject(
        items: List<T>,
        nameOf: (T) -> String,
        merge: (T, T) -> T,
    ): List<T> {
        val merged = LinkedHashMap<String, T>()
        items.forEach { item ->
            val key = normalizeSubjectKey(nameOf(item))
            val old = merged[key]
            merged[key] = if (old == null) item else merge(old, item)
        }
        return merged.values.toList()
    }

    /**
     * Ключ похожих названий для «Антиповтора»: пунктуация и регистр не важны,
     * а уточнение «язык» в скобках не отличает предмет от его короткой формы:
     * «Иностранный язык (немецкий язык)» и «Иностранный язык (немецкий)»
     * дают один ключ.
     */
    fun similarSubjectKey(name: String): String {
        val lower = name.trim().lowercase().replace('ё', 'е')
        val open = lower.indexOf('(')
        val closed = lower.lastIndexOf(')')
        val baseRaw = if (open >= 0) lower.substring(0, open) else lower
        val parenRaw = if (open >= 0 && closed > open) lower.substring(open + 1, closed) else ""
        // Без Unicode-классов в Regex: Kotlin/Native (iOS) их не поддерживает.
        fun words(raw: String): List<String> {
            val out = ArrayList<String>()
            val current = StringBuilder()
            raw.forEach { ch ->
                if (ch.isLetterOrDigit()) {
                    current.append(ch)
                } else if (current.isNotEmpty()) {
                    out.add(current.toString())
                    current.clear()
                }
            }
            if (current.isNotEmpty()) out.add(current.toString())
            return out
        }
        val base = words(baseRaw).joinToString(" ")
        val paren = words(parenRaw).filter { it != "язык" }.joinToString(" ")
        return if (paren.isBlank()) base else "$base $paren"
    }

    /** Убирает похожие названия предметов, объединяя их оценки в первый из них. */
    fun dedupeSimilarSubjects(items: List<ReportCardSourceSubject>): List<ReportCardSourceSubject> {
        val merged = LinkedHashMap<String, ReportCardSourceSubject>()
        items.forEach { item ->
            val key = similarSubjectKey(item.name)
            val old = merged[key]
            merged[key] = if (old == null) {
                item
            } else {
                ReportCardSourceSubject(
                    name = old.name,
                    grades = (old.grades + item.grades).distinctBy { it.id },
                )
            }
        }
        return merged.values.toList()
    }

    /** Строгая дедупликация списка названий предметов. */
    fun dedupeSubjectNames(names: List<String>): List<String> {
        val seen = LinkedHashMap<String, String>()
        names.forEach { name ->
            val key = normalizeSubjectKey(name)
            if (!seen.containsKey(key)) seen[key] = name.trim()
        }
        return seen.values.toList()
    }

    /**
     * Собирает уникальные предметы из каталога и оценок. Один предмет,
     * пришедший из API несколько раз (в разном регистре/с лишними пробелами),
     * превращается в одну строку с объединённым списком оценок.
     */
    fun sourceSubjects(
        subjects: List<Subject>,
        allGrades: List<Grade>,
    ): List<ReportCardSourceSubject> {
        val active = allGrades.filterNot { it.isDeleted }
        val hiddenGuids = subjects.filter { it.hidden }.map { it.subjectGuid }.toSet()
        val hiddenKeys = subjects.filter { it.hidden }
            .map { normalizeSubjectKey(it.name) }
            .toSet()
        val nameByGuid = mutableMapOf<String, String>()
        subjects.forEach { subject ->
            if (subject.subjectGuid.isNotBlank() && subject.name.isNotBlank()) {
                nameByGuid[subject.subjectGuid] = subject.name.trim()
            }
        }
        active.forEach { grade ->
            if (grade.subjectGuid.isNotBlank() && grade.subject.isNotBlank() &&
                nameByGuid[grade.subjectGuid].isNullOrBlank()
            ) {
                nameByGuid[grade.subjectGuid] = grade.subject.trim()
            }
        }

        val merged = LinkedHashMap<String, ReportCardSourceSubject>()
        fun add(name: String, grade: Grade? = null) {
            val clean = name.trim().ifBlank { "Предмет" }
            val key = normalizeSubjectKey(clean)
            val existing = merged[key]
            val grades = if (existing == null) {
                listOfNotNull(grade)
            } else {
                (existing.grades + listOfNotNull(grade)).distinctBy { it.id }
            }
            merged[key] = ReportCardSourceSubject(
                name = existing?.name?.takeIf { it.isNotBlank() } ?: clean,
                grades = grades,
            )
        }
        subjects.filterNot { it.hidden }.forEach { add(it.name) }
        active.forEach { grade ->
            val name = nameByGuid[grade.subjectGuid] ?: grade.subject
            val key = normalizeSubjectKey(name.ifBlank { "Предмет" })
            if (grade.subjectGuid in hiddenGuids || key in hiddenKeys) return@forEach
            add(name.ifBlank { "Предмет" }, grade)
        }
        return merged.values.sortedBy { normalizeSubjectKey(it.name) }
    }

    /** Доступные периоды для выбранного режима. */
    fun periodOptions(periods: List<Period>, mode: ReportCardMode): List<ReportPeriodOption> {
        val quarters = periods
            .filter { it.kind() == PeriodKind.QUARTER }
            .sortedBy { DateTools.parseDate(it.dateBegin) ?: LocalDate(9999, 12, 31) }
        val semesters = periods
            .filter { it.kind() == PeriodKind.SEMESTER }
            .sortedBy { DateTools.parseDate(it.dateBegin) ?: LocalDate(9999, 12, 31) }
        return when (mode) {
            ReportCardMode.QUARTER -> quarters.mapIndexed { index, period ->
                optionOf(period, index)
            }

            ReportCardMode.SEMESTER -> if (semesters.isNotEmpty()) {
                semesters.mapIndexed { index, period -> optionOf(period, index) }
            } else {
                // В некоторых школах портал не отдаёт полугодия отдельно:
                // собираем их из пар четвертей, чтобы выбор всё равно работал.
                quarters.chunked(2).filter { it.isNotEmpty() }.mapIndexed { index, pair ->
                    ReportPeriodOption(
                        id = "sem-${index + 1}",
                        label = "${index + 1} полуг.",
                        title = "${index + 1}-е полугодие",
                        kind = PeriodKind.SEMESTER,
                        dateBegin = pair.first().dateBegin,
                        dateEnd = pair.last().dateEnd,
                    )
                }
            }

            ReportCardMode.ALL -> {
                val base = if (quarters.isNotEmpty()) {
                    quarters.mapIndexed { index, period -> optionOf(period, index) }
                } else {
                    semesters.mapIndexed { index, period -> optionOf(period, index) }
                }
                val yearPeriod = periods.firstOrNull { it.kind() == PeriodKind.YEAR }
                val begins = periods.mapNotNull { DateTools.parseDate(it.dateBegin) }
                val ends = periods.mapNotNull { DateTools.parseDate(it.dateEnd) }
                val year = ReportPeriodOption(
                    id = "year",
                    label = "Год",
                    title = yearPeriod?.name?.takeIf { it.isNotBlank() } ?: "Учебный год",
                    kind = PeriodKind.YEAR,
                    dateBegin = yearPeriod?.dateBegin ?: begins.minOrNull()?.let { DateTools.format(it) }.orEmpty(),
                    dateEnd = yearPeriod?.dateEnd ?: ends.maxOrNull()?.let { DateTools.format(it) }.orEmpty(),
                    periodGuid = yearPeriod?.periodGuid.orEmpty(),
                    periodName = yearPeriod?.name.orEmpty(),
                    isYear = true,
                )
                base + year
            }
        }
    }

    private fun optionOf(period: Period, index: Int): ReportPeriodOption {
        val label = period.shortTitle().ifBlank { "${index + 1} период" }
        val title = period.displayName().ifBlank { label }
        return ReportPeriodOption(
            id = "period-${period.periodGuid.ifBlank { period.sysGuid.ifBlank { index.toString() } }}",
            label = label,
            title = title,
            kind = period.kind(),
            dateBegin = period.dateBegin,
            dateEnd = period.dateEnd,
            periodGuid = period.periodGuid,
            periodName = period.name,
        )
    }

    /** Бейдж по итоговым оценкам выбранных предметов. */
    fun badgeFor(marks: List<Int>): String? {
        if (marks.isEmpty()) return null
        if (marks.all { it == 5 }) return "Отличник"
        if (marks.all { it == 5 || it == 4 }) return "Хорошист"
        return null
    }

    /**
     * Строит таблицу табеля: строки предметов (после строгой дедупликации),
     * колонки выбранных периодов, средние и бейдж.
     */
    fun buildTable(
        mode: ReportCardMode,
        selectedOption: ReportPeriodOption?,
        allOptions: List<ReportPeriodOption>,
        sources: List<ReportCardSourceSubject>,
        totals: List<PeriodTotal>,
        selectedKeys: Set<String>?,
        antiRepeat: Boolean = true,
        hideWithoutMark: Boolean = true,
    ): ReportCardTable {
        val fallback = ReportPeriodOption(
            id = "all",
            label = "Итог",
            title = "Период",
            kind = PeriodKind.YEAR,
            dateBegin = "",
            dateEnd = "",
            isYear = true,
        )
        val columns: List<ReportPeriodOption> = when (mode) {
            ReportCardMode.ALL -> allOptions.ifEmpty { listOf(fallback) }
            else -> listOfNotNull(selectedOption ?: allOptions.firstOrNull()).ifEmpty { listOf(fallback) }
        }

        val deduped = dedupeBySubject(
            items = sources,
            nameOf = { it.name },
            merge = { first, second ->
                ReportCardSourceSubject(
                    name = first.name.trim().ifBlank { second.name.trim() },
                    grades = (first.grades + second.grades).distinctBy { it.id },
                )
            },
        )
        val unique = if (antiRepeat) dedupeSimilarSubjects(deduped) else deduped
        val filtered = if (selectedKeys == null) {
            unique
        } else {
            unique.filter { normalizeSubjectKey(it.name) in selectedKeys }
        }

        val built = filtered.map { source ->
            val key = normalizeSubjectKey(source.name)
            val marks = columns.map { column -> markFor(key, source.grades, column, totals) }
            val average = if (mode == ReportCardMode.ALL) {
                GradeCalculator.average(source.grades)
            } else {
                GradeCalculator.average(gradesInColumn(source.grades, columns.first()))
            }
            val finalMark = when (mode) {
                ReportCardMode.ALL -> marks.lastOrNull() ?: predicted(average)
                else -> marks.firstOrNull() ?: predicted(average)
            }?.takeIf { it in 1..5 }
            source to ReportCardRow(
                name = source.name,
                marks = marks,
                finalMark = finalMark,
                average = average,
            )
        }
        // Предметы без оценки за выбранный период (например, внеурочная
        // деятельность) по умолчанию в табель не попадают.
        val visible = if (hideWithoutMark) {
            built.filter { (_, row) -> row.marks.any { mark -> mark != null } }
        } else {
            built
        }
        val rows = visible.map { it.second }

        val scopeGrades = if (mode == ReportCardMode.ALL) {
            visible.flatMap { (source, _) -> source.grades.filterNot { grade -> grade.isDeleted } }
        } else {
            visible.flatMap { (source, _) -> gradesInColumn(source.grades, columns.first()) }
        }
        val overall = GradeCalculator.average(scopeGrades)
        val badgeMarks = rows.mapNotNull { row ->
            row.finalMark ?: row.average.takeIf { it > 0 }?.let { GradeCalculator.predicted(it) }
        }
        val badge = if (rows.isNotEmpty() && badgeMarks.size == rows.size) {
            badgeFor(badgeMarks)
        } else {
            null
        }
        val periodLabel = if (mode == ReportCardMode.ALL) {
            "Итоги за учебный год"
        } else {
            selectedOption?.title ?: columns.first().title.ifBlank { "Период" }
        }
        return ReportCardTable(
            periodLabel = periodLabel,
            columns = columns.map { it.label },
            rows = rows,
            overallAverage = overall,
            badge = badge,
        )
    }

    private fun predicted(average: Double): Int? =
        if (average > 0) GradeCalculator.predicted(average) else null

    private fun markFor(
        key: String,
        grades: List<Grade>,
        column: ReportPeriodOption,
        totals: List<PeriodTotal>,
    ): Int? {
        val total = totals.firstOrNull { total ->
            normalizeSubjectKey(total.subjectName) == key && (
                (column.periodGuid.isNotBlank() && total.periodGuid == column.periodGuid) ||
                    (column.periodName.isNotBlank() &&
                        total.periodName.trim().equals(column.periodName.trim(), ignoreCase = true))
                )
        }?.mark?.takeIf { it in 1..5 }
        if (total != null) return total
        val average = GradeCalculator.average(gradesInColumn(grades, column))
        return predicted(average)
    }

    private fun gradesInColumn(grades: List<Grade>, column: ReportPeriodOption): List<Grade> {
        val active = grades.filterNot { it.isDeleted }
        if (column.dateBegin.isBlank() || column.dateEnd.isBlank()) return active
        val start = DateTools.parseDate(column.dateBegin) ?: return active
        val end = DateTools.parseDate(column.dateEnd) ?: return active
        return active.filter { grade ->
            val date = DateTools.parseDate(grade.date)
            date == null || (date >= start && date <= end)
        }
    }

    /** Сколько колонок сетки нужно для формата: 1 или 2. */
    fun gridColumns(table: ReportCardTable, aspect: ReportCardAspect): Int {
        val rows = table.rows.size
        // Две колонки — только для табеля с одной колонкой оценок: так в
        // ячейке остаётся место для названия предмета и среднего балла.
        if (table.columns.size != 1) return 1
        val many = when (aspect) {
            ReportCardAspect.AUTO -> false
            ReportCardAspect.STORY -> rows > 4
            ReportCardAspect.POST -> rows > 6
            ReportCardAspect.SQUARE -> rows > 5
        }
        return if (many) 2 else 1
    }

    fun gridRowsCount(rowCount: Int, columns: Int): Int =
        if (rowCount == 0) 1 else ceil(rowCount.toDouble() / columns.coerceAtLeast(1)).toInt()
}
