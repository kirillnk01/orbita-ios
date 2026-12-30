package ru.csho.diary.domain

import ru.csho.diary.domain.model.Account
import ru.csho.diary.domain.model.Role

/**
 * Приветствие на главном экране.
 *
 * Для ученика — имя ученика: «Добрый вечер, Кирилл».
 * Для родителя — имя родителя из `Account.parentName` или просто
 * «Добрый вечер!»: имя ребёнка вместо имени родителя не подставляется.
 */
object Greeting {
    fun partOfDay(hour: Int): String = when (hour) {
        in 5..11 -> "Доброе утро"
        in 12..16 -> "Добрый день"
        in 17..22 -> "Добрый вечер"
        else -> "Доброй ночи"
    }

    /**
     * Имя для приветствия. Из API приходит «Фамилия Имя Отчество» (или
     * «Фамилия Имя»), поэтому берём второе слово. Если имя введено вручную
     * одним словом («Кирилл») — возвращаем его целиком.
     */
    fun firstName(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> parts[1]
            parts.isNotEmpty() -> parts[0]
            else -> ""
        }
    }

    /** Родитель: роль «Родитель», указано имя родителя или детей несколько. */
    fun isParent(account: Account?, multipleChildren: Boolean = false): Boolean {
        if (account == null) return false
        return account.role == Role.PARENT ||
            !account.parentName.isNullOrBlank() ||
            multipleChildren
    }

    fun text(hour: Int, name: String?): String {
        val clean = name?.trim().orEmpty()
        return if (clean.isBlank()) "${partOfDay(hour)}!" else "${partOfDay(hour)}, ${firstName(clean)}"
    }

    fun forAccount(account: Account?, hour: Int, multipleChildren: Boolean = false): String {
        if (account == null) return partOfDay(hour)
        return if (isParent(account, multipleChildren)) {
            // Родителю: только его имя или без имени. Никогда — имя ребёнка.
            text(hour, account.parentName)
        } else {
            text(hour, account.name)
        }
    }

    /** Чип выбранного ребёнка под приветствием родителя: «Дневник: Кирилл • 8А ▾». */
    fun childChip(account: Account): String {
        val name = firstName(account.name).ifBlank { account.shortName }
        val grade = account.grade.trim()
        val body = if (grade.isBlank()) name else "$name • $grade"
        return "Дневник: $body ▾"
    }
}
