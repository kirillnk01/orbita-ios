package ru.csho.diary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.csho.diary.domain.model.Account
import ru.csho.diary.domain.model.Role

class GreetingTest {
    private fun account(
        name: String,
        grade: String = "8А",
        role: Role = Role.STUDENT,
        parentName: String? = null,
        sid: String = "",
    ) = Account(
        guid = "g-$name",
        apikey = "k",
        name = name,
        grade = grade,
        role = role,
        parentName = parentName,
        sid = sid,
    )

    @Test
    fun `student gets greeting with own name`() {
        val student = account("Смирнов Кирилл")
        assertEquals("Добрый вечер, Кирилл", Greeting.forAccount(student, hour = 19))
        assertFalse(Greeting.isParent(student))
    }

    @Test
    fun `full name takes given name not surname`() {
        val student = account("Николаев Кирилл Викторович")
        assertEquals("Доброе утро, Кирилл", Greeting.forAccount(student, hour = 8))
    }

    @Test
    fun `manual single word name is used as is`() {
        val student = account("Кирилл")
        assertEquals("Добрый день, Кирилл", Greeting.forAccount(student, hour = 13))
    }

    @Test
    fun `parent gets greeting with parent name, never the child name`() {
        val parent = account("Смирнов Кирилл", parentName = "Смирнова Елена")
        val text = Greeting.forAccount(parent, hour = 19)
        assertEquals("Добрый вечер, Елена", text)
        assertTrue(text.contains("Елена"))
        assertFalse(text.contains("Кирилл"))
    }

    @Test
    fun `parent without name gets greeting without name`() {
        val parent = account("Смирнов Кирилл")
        // Несколько детей в одном аккаунте Госуслуг: роль определяется по детям.
        assertEquals("Добрый вечер!", Greeting.forAccount(parent, hour = 19, multipleChildren = true))
    }

    @Test
    fun `role parent also counts as parent`() {
        val parent = account("Смирнова Елена", role = Role.PARENT)
        assertTrue(Greeting.isParent(parent))
        assertEquals("Добрый день!", Greeting.forAccount(parent, hour = 13))
    }

    @Test
    fun `child chip shows first name and grade`() {
        val child = account("Смирнов Кирилл", grade = "8А")
        assertEquals("Дневник: Кирилл • 8А ▾", Greeting.childChip(child))
        assertEquals("Дневник: Кирилл ▾", Greeting.childChip(account("Смирнов Кирилл", grade = "")))
    }

    @Test
    fun `part of day matches hours`() {
        assertEquals("Доброе утро", Greeting.partOfDay(8))
        assertEquals("Добрый день", Greeting.partOfDay(14))
        assertEquals("Добрый вечер", Greeting.partOfDay(20))
        assertEquals("Доброй ночи", Greeting.partOfDay(2))
    }
}
