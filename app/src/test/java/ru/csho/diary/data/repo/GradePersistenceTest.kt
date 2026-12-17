package ru.csho.diary.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.csho.diary.data.local.GradeEntity
import ru.csho.diary.data.local.toDomain
import ru.csho.diary.domain.GradeCalculator
import ru.csho.diary.domain.model.Grade
import ru.csho.diary.domain.model.Period

/**
 * Проверка сохранения и выборки оценок без потерь.
 *
 * Таблица Room заменена словарём по первичному ключу: `@Upsert` с
 * `OnConflictStrategy.REPLACE` ведёт себя так же — запись с тем же `id`
 * затирает прежнюю строку. Если генератор ID совпадает по двум разным
 * предметам или двум оценкам одного дня, тест сразу это заметит.
 */
class GradePersistenceTest {

    private data class StoredMark(
        val subjectGuid: String,
        val subjectName: String,
        val date: String,
        val value: Int,
        val markGuid: String,
    )

    private fun allocateAndSave(
        accountId: String,
        marks: List<StoredMark>,
        periodKey: String = "Q2",
    ): Map<String, GradeEntity> {
        val ids = GradeIdAllocator(accountId) { periodKey }
        val table = LinkedHashMap<String, GradeEntity>()
        marks.forEachIndexed { index, mark ->
            val allocated = ids.allocate(
                subjectGuid = mark.subjectGuid,
                subjectName = mark.subjectName,
                date = mark.date,
                value = mark.value,
                markGuid = mark.markGuid,
            )
            val row = GradeEntity(
                id = allocated.id,
                accountId = accountId,
                subject = mark.subjectName,
                subjectGuid = mark.subjectGuid,
                journalGuid = "journal-${mark.subjectGuid}",
                teacher = "",
                date = mark.date,
                value = mark.value,
                weight = 1.0,
                typeName = "lesson",
                comment = "",
                isNew = false,
                seen = true,
                createdAt = 1_000L + index,
            )
            // Аналог @Upsert / OnConflictStrategy.REPLACE по первичному ключу.
            table[row.id] = row
        }
        return table
    }

    @Test
    fun `same day grades across subjects and duplicate grades are all saved`() {
        val marks = listOf(
            StoredMark("subj-alg", "Алгебра", "21.11.2026", 5, "mark-1"),
            StoredMark("subj-alg", "Алгебра", "21.11.2026", 5, "mark-2"),
            StoredMark("subj-alg", "Алгебра", "21.11.2026", 4, "mark-3"),
            StoredMark("subj-rus", "Русский язык", "21.11.2026", 5, "mark-1"),
            StoredMark("subj-rus", "Русский язык", "21.11.2026", 5, "mark-2"),
            StoredMark("subj-phys", "Физика", "21.11.2026", 3, "mark-1"),
            StoredMark("subj-phys", "Физика", "21.11.2026", 3, "mark-2"),
            StoredMark("subj-chem", "Химия", "22.11.2026", 5, "mark-4"),
        )

        val table = allocateAndSave("acc-1", marks)

        assertEquals("Все оценки должны остаться в БД", marks.size, table.size)
        val bySubject = table.values.groupBy { it.subject }
        assertEquals(listOf("Алгебра", "Русский язык", "Физика", "Химия"), bySubject.keys.toList())
        assertEquals(listOf(5, 5, 4), bySubject.getValue("Алгебра").map { it.value })
        assertEquals(listOf(5, 5), bySubject.getValue("Русский язык").map { it.value })
        assertEquals(listOf(3, 3), bySubject.getValue("Физика").map { it.value })
    }

    @Test
    fun `saved grades return to UI filtered by period and account`() {
        val marks = listOf(
            StoredMark("subj-alg", "Алгебра", "21.11.2026", 5, "mark-1"),
            StoredMark("subj-alg", "Алгебра", "21.11.2026", 5, "mark-2"),
            StoredMark("subj-rus", "Русский язык", "21.11.2026", 4, "mark-3"),
            StoredMark("subj-phys", "Физика", "21.11.2026", 3, "mark-4"),
        )
        val table = allocateAndSave("acc-1", marks)
        // Другой аккаунт с тем же набором не должен попасть в выборку acc-1.
        allocateAndSave("acc-2", marks)

        val rows = table.values.filter { it.accountId == "acc-1" }
        val uiGrades: List<Grade> = rows.map { it.toDomain() }
        val period = Period(
            sysGuid = "p2",
            periodGuid = "pg2",
            name = "II четверть",
            dateBegin = "01.11.2026",
            dateEnd = "31.12.2026",
            gradeTypeGuid = "2",
        )
        val inPeriod = GradeCalculator.inPeriod(uiGrades, period)

        assertEquals(4, inPeriod.size)
        val bySubject = inPeriod.groupBy { it.subject }
        assertEquals(2, bySubject.getValue("Алгебра").size)
        assertEquals(1, bySubject.getValue("Русский язык").size)
        assertEquals(1, bySubject.getValue("Физика").size)
        assertEquals(
            inPeriod.map { it.id }.toSet().size,
            inPeriod.size,
        )
    }

    @Test
    fun `id includes account subject period date value guid and index`() {
        val allocator = GradeIdAllocator("acc-1") { date ->
            if (date.startsWith("21.11")) "Q2" else "Q3"
        }
        val first = allocator.allocate("subj-alg", "Алгебра", "21.11.2026", 5, "g-1")
        val second = allocator.allocate("subj-alg", "Алгебра", "21.11.2026", 5, "g-2")
        val otherSubject = allocator.allocate("subj-rus", "Русский язык", "21.11.2026", 5, "g-1")
        val otherPeriod = allocator.allocate("subj-alg", "Алгебра", "21.03.2027", 5, "g-3")

        val parts = first.id.split('|')
        assertEquals("acc-1", parts[0])
        assertEquals("subj-alg", parts[1])
        assertEquals("Алгебра", parts[2])
        assertEquals("Q2", parts[3])
        assertEquals("21.11.2026", parts[4])
        assertEquals("5", parts[5])
        assertEquals("g-1", parts[6])
        assertEquals("0", parts[7])
        assertEquals("1", second.id.split('|')[7])

        val all = listOf(first.id, second.id, otherSubject.id, otherPeriod.id)
        assertTrue(GradeIdAllocator.duplicates(all).isEmpty())
        assertEquals(4, all.toSet().size)
        assertTrue("ID второго предмета отличается", first.id != otherSubject.id)
        assertTrue("ID другого периода отличается", first.id != otherPeriod.id)
    }
}
