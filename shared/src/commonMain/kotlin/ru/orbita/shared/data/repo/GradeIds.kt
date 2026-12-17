package ru.orbita.shared.data.repo

/**
 * Раздаёт стабильные уникальные ID оценкам в пределах одного батча записи.
 *
 * В ключ входят:
 *  * идентификатор аккаунта;
 *  * идентификатор и название предмета;
 *  * период (четверть/полугодие, определённый по дате оценки);
 *  * дата оценки;
 *  * значение оценки;
 *  * SYS_GUID отметки (если есть);
 *  * порядковый индекс отметки внутри этого предмета и даты.
 *
 * Поэтому две пятёрки по разным предметам, две оценки за один день и две
 * одинаковые оценки по одному предмету всегда получают разные первичные
 * ключи и не затирают друг друга при `OnConflictStrategy.REPLACE`.
 */
class GradeIdAllocator(
    private val accountId: String,
    private val periodResolver: (String) -> String = { "none" },
) {

    data class Allocated(val id: String, val occurrence: Int)

    private val counters = HashMap<String, Int>()

    fun allocate(
        subjectGuid: String,
        subjectName: String,
        date: String,
        value: Int,
        markGuid: String = "",
    ): Allocated {
        val cleanAccount = clean(accountId)
        val subjectId = clean(subjectGuid).ifBlank { clean(subjectName) }
        val subjectLabel = clean(subjectName).ifBlank { subjectId }
        val period = clean(periodResolver(date)).ifBlank { "none" }
        val day = clean(date)
        val guid = clean(markGuid).ifBlank { "no-guid" }
        // Индекс считается внутри предмета и даты, без привязки к значению:
        // две одинаковые пятёрки в один день получают 0 и 1.
        val counterKey = "$cleanAccount|$subjectId|$period|$day"
        val occurrence = counters[counterKey] ?: 0
        counters[counterKey] = occurrence + 1
        val id = listOf(
            cleanAccount,
            subjectId,
            subjectLabel,
            period,
            day,
            value.toString(),
            guid,
            occurrence.toString(),
        ).joinToString("|")
        return Allocated(id = id, occurrence = occurrence)
    }

    companion object {
        private fun clean(value: String): String =
            value.trim()
                .replace('|', '/')
                .replace('\n', ' ')
                .replace('\r', ' ')

        /**
         * Формат ID до этой правки. Нужен только для того, чтобы при первом
         * запуске новой версии найти прежнюю строку и не пометить старую
         * оценку как «новую» и не потерять её `createdAt`/`seen`.
         */
        fun legacyId(guid: String, date: String, value: Int, occurrence: Int): String =
            "$guid-$date-$value-$occurrence"

        /** Формат ID из версии 26.02.05: `accountId|guid|date|value|occurrence`. */
        fun previousFormatId(
            accountId: String,
            guid: String,
            date: String,
            value: Int,
            occurrence: Int,
        ): String = "$accountId|$guid|$date|$value|$occurrence"

        /** Диагностика: какие ID встретились в батче больше одного раза. */
        fun duplicates(ids: List<String>): Map<String, Int> =
            ids.groupingBy { it }.eachCount().filterValues { it > 1 }
    }
}

/**
 * Решение «считать ли отметку новой» вынесено в чистую функцию, чтобы его
 * можно было покрыть unit-тестами без Room/Android.
 *
 * Правила:
 *  * базовая выгрузка (пустая таблица) — никогда не новая;
 *  * отметка старше окна свежести — никогда не новая;
 *  * появившаяся впервые (или восстановленная после удаления) — новая;
 *  * исправленная — новая, если прежняя уже была новой или правка свежая;
 *  * уже известная — сохраняет прежний флаг (IS_NEW портала игнорируется).
 */
object GradeNewness {
    fun isNew(
        baseline: Boolean,
        hasPrevious: Boolean,
        previousIsDeleted: Boolean,
        previousIsNew: Boolean,
        corrected: Boolean,
        recent: Boolean,
    ): Boolean = when {
        baseline -> false
        !hasPrevious -> recent
        previousIsDeleted -> recent
        corrected -> previousIsNew || recent
        else -> previousIsNew
    }
}
