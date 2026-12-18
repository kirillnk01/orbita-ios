package ru.orbita.shared.domain

import ru.orbita.shared.core.DateTools
import ru.orbita.shared.domain.model.Grade
import kotlin.math.roundToInt

object GradeCalculator {
    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun format(value: Double): String {
        if (value <= 0.0) return "—"
        val rounded = round2(value)
        val whole = rounded.toInt()
        val cents = ((rounded - whole) * 100.0).roundToInt().coerceIn(0, 99)
        return "$whole.${cents.toString().padStart(2, '0')}"
    }

    fun average(grades: List<Grade>): Double {
        val active = grades.filterNot { it.isDeleted }
        if (active.isEmpty()) return 0.0
        var sum = 0.0
        var weight = 0.0
        active.forEach { grade ->
            val w = grade.weight.takeIf { it > 0.0 } ?: 1.0
            sum += grade.value * w
            weight += w
        }
        return if (weight == 0.0) 0.0 else round2(sum / weight)
    }

    /** Сколько ещё пятёрок нужно, чтобы средний дотянул до [target]. */
    fun marksNeededForTarget(grades: List<Grade>, target: Double): Int? {
        val active = grades.filterNot { it.isDeleted }
        if (active.isEmpty()) return null
        val sum = active.sumOf { it.value * (it.weight.takeIf { w -> w > 0.0 } ?: 1.0) }
        val weight = active.sumOf { it.weight.takeIf { w -> w > 0.0 } ?: 1.0 }
        if (weight <= 0.0) return null
        if (sum / weight >= target) return 0
        var k = 0
        while (k < 200) {
            if ((sum + 5.0 * k) / (weight + k) >= target) return k
            k++
        }
        return null
    }

    fun predicted(avg: Double): Int = when {
        avg >= 4.5 -> 5
        avg >= 3.5 -> 4
        avg >= 2.5 -> 3
        avg > 0.0 -> 2
        else -> 0
    }

    fun <T> sortWithNewFirst(
        items: List<T>,
        hasNew: (T) -> Boolean,
        lastDate: (T) -> String?,
    ): List<T> = items.sortedWith(
        compareByDescending<T> { hasNew(it) }
            .thenByDescending { item ->
                DateTools.parseDate(lastDate(item))?.toEpochDays() ?: Long.MIN_VALUE
            },
    )
}
