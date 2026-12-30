package ru.csho.diary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.csho.diary.domain.model.Grade
import ru.csho.diary.domain.model.Period
import ru.csho.diary.domain.model.PeriodTotal
import ru.csho.diary.domain.model.Subject

class ReportCardBuilderTest {

    private fun grade(
        id: String,
        subject: String,
        date: String,
        value: Int,
        guid: String = subject,
    ) = Grade(
        id = id,
        subject = subject,
        subjectGuid = guid,
        journalGuid = "j-$guid",
        teacher = "Учитель",
        date = date,
        value = value,
        weight = 1.0,
        typeName = "Практическая",
        comment = "",
        isNew = false,
    )

    private fun subject(guid: String, name: String) = Subject(
        subjectGuid = guid,
        name = name,
        journalGuid = "j-$guid",
        teacher = "",
        average = 0.0,
        serverMark = null,
        periodName = "",
        goal = 0,
        hidden = false,
        emoji = "",
        shortName = "",
        tag = "",
        roomHint = "",
    )

    private fun period(
        guid: String,
        name: String,
        begin: String,
        end: String,
        type: String,
    ) = Period(
        sysGuid = guid,
        periodGuid = guid,
        name = name,
        dateBegin = begin,
        dateEnd = end,
        gradeTypeGuid = type,
    )

    private fun total(
        subject: String,
        periodGuid: String,
        periodName: String,
        mark: Int?,
    ) = PeriodTotal(
        subjectGuid = subject,
        subjectName = subject,
        periodGuid = periodGuid,
        periodName = periodName,
        mark = mark,
        average = mark?.toDouble() ?: 0.0,
        count = 1,
    )

    private val periods = listOf(
        period("q1", "I четверть", "01.09.2026", "30.10.2026", "1"),
        period("q2", "II четверть", "09.11.2026", "30.12.2026", "2"),
        period("q3", "III четверть", "11.01.2027", "30.03.2027", "3"),
        period("q4", "IV четверть", "12.04.2027", "30.05.2027", "4"),
        period("y", "Учебный год", "01.09.2026", "30.05.2027", "9"),
    )

    @Test
    fun `normalizes subject key`() {
        assertEquals("русский язык", ReportCardBuilder.normalizeSubjectKey("  Русский   Язык  "))
    }

    @Test
    fun `removes duplicate subject names with different case and spaces`() {
        val names = listOf(
            "Математика",
            " математика ",
            "МАТЕМАТИКА",
            "Русский   язык",
            "Русский язык",
            "Физика",
        )
        assertEquals(
            listOf("Математика", "Русский   язык", "Физика"),
            ReportCardBuilder.dedupeSubjectNames(names),
        )
    }

    @Test
    fun `dedupes duplicate subjects from api and merges grades into one row`() {
        val sources = listOf(
            ReportCardSourceSubject(
                "Математика",
                listOf(grade("g1", "Математика", "10.10.2026", 5)),
            ),
            ReportCardSourceSubject(
                " математика ",
                listOf(
                    grade("g2", " математика ", "20.10.2026", 4),
                    grade("g3", " математика ", "25.10.2026", 5),
                ),
            ),
            ReportCardSourceSubject("Физика", listOf(grade("g4", "Физика", "12.10.2026", 4))),
        )
        val option = ReportCardBuilder.periodOptions(periods, ReportCardMode.QUARTER).first()
        val table = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = option,
            allOptions = ReportCardBuilder.periodOptions(periods, ReportCardMode.QUARTER),
            sources = sources,
            totals = emptyList(),
            selectedKeys = null,
        )
        assertEquals(2, table.rows.size)
        assertEquals(listOf("Математика", "Физика"), table.rows.map { it.name })
        val math = table.rows.first()
        // Дубликаты объединены: средний считается по всем трём оценкам.
        assertEquals(4.67, math.average, 0.01)
        assertEquals(1, table.columns.size)
        // Колонок оценок по предмету — одна на период.
        assertEquals(1, math.marks.size)
    }

    @Test
    fun `sourceSubjects merges repeated catalog subjects`() {
        val subjects = listOf(
            subject("m1", "Математика"),
            subject("m2", "МАТЕМАТИКА "),
            subject("p1", "Физика"),
        )
        val grades = listOf(
            grade("g1", "Математика", "10.10.2026", 5, guid = "m1"),
            grade("g2", "МАТЕМАТИКА ", "11.10.2026", 4, guid = "m2"),
        )
        val result = ReportCardBuilder.sourceSubjects(subjects, grades)
        assertEquals(2, result.size)
        val math = result.first { it.name.equals("Математика", ignoreCase = true) }
        assertEquals(2, math.grades.size)
    }

    @Test
    fun `builds quarter and semester options`() {
        val quarters = ReportCardBuilder.periodOptions(periods, ReportCardMode.QUARTER)
        assertEquals(4, quarters.size)
        assertEquals("1 четв.", quarters.first().label)
        val semesters = ReportCardBuilder.periodOptions(periods, ReportCardMode.SEMESTER)
        // Полугодий в портале нет — собираются из пар четвертей.
        assertEquals(2, semesters.size)
        assertEquals("01.09.2026", semesters[0].dateBegin)
        assertEquals("30.12.2026", semesters[0].dateEnd)
        assertEquals("11.01.2027", semesters[1].dateBegin)
        assertEquals("30.05.2027", semesters[1].dateEnd)
    }

    @Test
    fun `all mode includes every period and year column`() {
        val all = ReportCardBuilder.periodOptions(periods, ReportCardMode.ALL)
        assertEquals(5, all.size)
        assertEquals(listOf("1 четв.", "2 четв.", "3 четв.", "4 четв.", "Год"), all.map { it.label })
        assertTrue(all.last().isYear)
    }

    @Test
    fun `uses period totals and predicts mark from grades`() {
        val quarters = ReportCardBuilder.periodOptions(periods, ReportCardMode.QUARTER)
        val q2 = quarters[1]
        val sources = listOf(
            ReportCardSourceSubject(
                "Математика",
                listOf(
                    grade("g1", "Математика", "10.11.2026", 5),
                    grade("g2", "Математика", "15.11.2026", 4),
                ),
            ),
            ReportCardSourceSubject(
                "Физика",
                listOf(grade("g3", "Физика", "16.11.2026", 4)),
            ),
        )
        val table = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = q2,
            allOptions = quarters,
            sources = sources,
            totals = listOf(total("Физика", "q2", "II четверть", 5)),
            selectedKeys = null,
        )
        val math = table.rows.first { it.name == "Математика" }
        val physics = table.rows.first { it.name == "Физика" }
        // Математике итог не выставлен — прогноз по оценкам четверти (4.5 → 5).
        assertEquals(5, math.marks.first())
        // Физике итог берётся из totals портала.
        assertEquals(5, physics.marks.first())
        assertEquals(5, physics.finalMark)
        assertEquals("2-я четверть", table.periodLabel)
    }

    @Test
    fun `badge is otlichnik for all fives and horoshist for fours and fives`() {
        assertEquals("Отличник", ReportCardBuilder.badgeFor(listOf(5, 5, 5)))
        assertEquals("Хорошист", ReportCardBuilder.badgeFor(listOf(5, 4, 5)))
        assertNull(ReportCardBuilder.badgeFor(listOf(5, 3)))
        assertNull(ReportCardBuilder.badgeFor(emptyList()))
    }

    @Test
    fun `buildTable sets badge and overall average for selected subjects`() {
        val quarters = ReportCardBuilder.periodOptions(periods, ReportCardMode.QUARTER)
        val q1 = quarters.first()
        val sources = listOf(
            ReportCardSourceSubject("Математика", listOf(grade("g1", "Математика", "10.09.2026", 5))),
            ReportCardSourceSubject("Физика", listOf(grade("g2", "Физика", "11.09.2026", 4))),
            ReportCardSourceSubject("Химия", listOf(grade("g3", "Химия", "12.09.2026", 5))),
        )
        val table = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = q1,
            allOptions = quarters,
            sources = sources,
            totals = emptyList(),
            selectedKeys = null,
        )
        assertEquals("Хорошист", table.badge)
        assertEquals(4.67, table.overallAverage, 0.01)

        // Снимаем физику — остаются только пятёрки.
        val onlyFives = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = q1,
            allOptions = quarters,
            sources = sources,
            totals = emptyList(),
            selectedKeys = setOf("математика", "химия"),
        )
        assertEquals(2, onlyFives.rows.size)
        assertEquals("Отличник", onlyFives.badge)
        assertEquals(5.0, onlyFives.overallAverage, 0.01)
    }

    @Test
    fun `similar key matches language names with and without the word language`() {
        assertEquals(
            ReportCardBuilder.similarSubjectKey("Иностранный язык (немецкий язык)"),
            ReportCardBuilder.similarSubjectKey("Иностранный язык (немецкий)"),
        )
        assertEquals(
            ReportCardBuilder.similarSubjectKey("Труд (технология)"),
            ReportCardBuilder.similarSubjectKey(" труд (Технология) "),
        )
        assertTrue(
            ReportCardBuilder.similarSubjectKey("Математика") !=
                ReportCardBuilder.similarSubjectKey("Физика"),
        )
    }

    @Test
    fun `antiRepeat removes similar subject but keeps it when disabled`() {
        val quarters = ReportCardBuilder.periodOptions(periods, ReportCardMode.QUARTER)
        val q1 = quarters.first()
        val sources = listOf(
            ReportCardSourceSubject(
                "Иностранный язык (немецкий язык)",
                listOf(grade("g1", "Иностранный язык (немецкий язык)", "10.09.2026", 5)),
            ),
            ReportCardSourceSubject(
                "Иностранный язык (немецкий)",
                listOf(grade("g2", "Иностранный язык (немецкий)", "11.09.2026", 4)),
            ),
            ReportCardSourceSubject(
                "Математика",
                listOf(grade("g3", "Математика", "12.09.2026", 5)),
            ),
        )
        val on = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = q1,
            allOptions = quarters,
            sources = sources,
            totals = emptyList(),
            selectedKeys = null,
        )
        assertEquals(2, on.rows.size)
        val german = on.rows.first { it.name.contains("Иностранный") }
        // Объединённые оценки двух похожих предметов: (5 + 4) / 2 = 4.5.
        assertEquals(4.5, german.average, 0.01)

        val off = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = q1,
            allOptions = quarters,
            sources = sources,
            totals = emptyList(),
            selectedKeys = null,
            antiRepeat = false,
        )
        assertEquals(3, off.rows.size)
    }

    @Test
    fun `hides subjects without a mark for the period by default`() {
        val quarters = ReportCardBuilder.periodOptions(periods, ReportCardMode.QUARTER)
        val q1 = quarters.first()
        val sources = listOf(
            ReportCardSourceSubject(
                "Математика",
                listOf(grade("g1", "Математика", "10.09.2026", 5)),
            ),
            ReportCardSourceSubject("Внеурочная деятельность", emptyList()),
            ReportCardSourceSubject(
                "Физика",
                // Оценка только во второй четверти — в первой её нет.
                listOf(grade("g2", "Физика", "15.11.2026", 4)),
            ),
        )
        val hidden = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = q1,
            allOptions = quarters,
            sources = sources,
            totals = emptyList(),
            selectedKeys = null,
        )
        assertEquals(listOf("Математика"), hidden.rows.map { it.name })

        val shown = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = q1,
            allOptions = quarters,
            sources = sources,
            totals = emptyList(),
            selectedKeys = null,
            hideWithoutMark = false,
        )
        assertEquals(3, shown.rows.size)
        assertTrue(shown.rows.first { it.name == "Внеурочная деятельность" }.marks.all { it == null })
    }

    @Test
    fun `dedupes duplicate source rows inside buildTable`() {
        val quarters = ReportCardBuilder.periodOptions(periods, ReportCardMode.QUARTER)
        val sources = listOf(
            ReportCardSourceSubject("Русский язык", listOf(grade("g1", "Русский язык", "10.09.2026", 5))),
            ReportCardSourceSubject("  русский   язык", listOf(grade("g2", "Русский язык", "12.09.2026", 4))),
        )
        val table = ReportCardBuilder.buildTable(
            mode = ReportCardMode.QUARTER,
            selectedOption = quarters.first(),
            allOptions = quarters,
            sources = sources,
            totals = emptyList(),
            selectedKeys = null,
        )
        assertEquals(1, table.rows.size)
        assertEquals(4.5, table.rows.first().average, 0.01)
    }
}
