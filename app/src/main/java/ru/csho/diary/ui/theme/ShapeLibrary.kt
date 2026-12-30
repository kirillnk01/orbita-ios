package ru.csho.diary.ui.theme

import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.RoundedPolygon

/** Одна фигура библиотеки Material 3 Expressive. */
data class ExpressiveShapeOption(
    val id: String,
    val label: String,
    val polygon: RoundedPolygon,
)

/**
 * Фигуры Material 3 Expressive. Одна общая форма используется для плашек
 * оценок, индикаторов и кнопок PIN на экране блокировки.
 */
object ShapeLibrary {
    const val RANDOM_ID = "random"
    const val DEFAULT_WIDGET_ID = "default"

    val options: List<ExpressiveShapeOption> = listOf(
        ExpressiveShapeOption("circle", "Круг", MaterialShapes.Circle),
        ExpressiveShapeOption("square", "Квадрат", MaterialShapes.Square),
        ExpressiveShapeOption("slanted", "Наклонный", MaterialShapes.Slanted),
        ExpressiveShapeOption("arch", "Арка", MaterialShapes.Arch),
        ExpressiveShapeOption("semicircle", "Полукруг", MaterialShapes.SemiCircle),
        ExpressiveShapeOption("oval", "Овал", MaterialShapes.Oval),
        ExpressiveShapeOption("pill", "Капсула", MaterialShapes.Pill),
        ExpressiveShapeOption("arrow", "Стрелка", MaterialShapes.Arrow),
        ExpressiveShapeOption("fan", "Веер", MaterialShapes.Fan),
        ExpressiveShapeOption("diamond", "Ромб", MaterialShapes.Diamond),
        ExpressiveShapeOption("clamshell", "Ракушка", MaterialShapes.ClamShell),
        ExpressiveShapeOption("pentagon", "Пятиугольник", MaterialShapes.Pentagon),
        ExpressiveShapeOption("gem", "Самоцвет", MaterialShapes.Gem),
        ExpressiveShapeOption("very_sunny", "Солнце", MaterialShapes.VerySunny),
        ExpressiveShapeOption("sunny", "Солнышко", MaterialShapes.Sunny),
        ExpressiveShapeOption("cookie4", "Печенье 1", MaterialShapes.Cookie4Sided),
        ExpressiveShapeOption("cookie6", "Печенье 2", MaterialShapes.Cookie6Sided),
        ExpressiveShapeOption("cookie7", "Печенье 3", MaterialShapes.Cookie7Sided),
        ExpressiveShapeOption("cookie9", "Печенье 4", MaterialShapes.Cookie9Sided),
        ExpressiveShapeOption("cookie12", "Печенье 5", MaterialShapes.Cookie12Sided),
        ExpressiveShapeOption("clover4", "Клевер 1", MaterialShapes.Clover4Leaf),
        ExpressiveShapeOption("clover8", "Клевер 2", MaterialShapes.Clover8Leaf),
        ExpressiveShapeOption("burst", "Взрыв", MaterialShapes.Burst),
        ExpressiveShapeOption("soft_burst", "Мягкий взрыв", MaterialShapes.SoftBurst),
        ExpressiveShapeOption("boom", "Бум", MaterialShapes.Boom),
        ExpressiveShapeOption("soft_boom", "Мягкий бум", MaterialShapes.SoftBoom),
        ExpressiveShapeOption("flower", "Цветок", MaterialShapes.Flower),
        ExpressiveShapeOption("puffy", "Пухлый", MaterialShapes.Puffy),
        ExpressiveShapeOption("puffy_diamond", "Пухлый ромб", MaterialShapes.PuffyDiamond),
        ExpressiveShapeOption("ghostish", "Призрак", MaterialShapes.Ghostish),
        ExpressiveShapeOption("pixel_circle", "Пиксельный круг", MaterialShapes.PixelCircle),
        ExpressiveShapeOption("bun", "Булочка", MaterialShapes.Bun),
        ExpressiveShapeOption("heart", "Сердце", MaterialShapes.Heart),
    )

    private val byId = options.associateBy { it.id }
    private val shapeCache = mutableMapOf<String, Shape>()

    fun polygon(id: String): RoundedPolygon? = byId[id]?.polygon

    /** Compose-форма по id или null, если id неизвестен. */
    fun shape(id: String): Shape? = byId[id]?.let { option ->
        shapeCache.getOrPut(id) { RoundedPolygonShape(option.polygon) }
    }

    /** Случайная фигура из библиотеки. */
    fun randomPolygon(): RoundedPolygon = options.random().polygon

    /** Случайная Compose-форма из библиотеки. */
    fun randomShape(): Shape = RoundedPolygonShape(options.random().polygon)

    /** Русское название фигуры по id. */
    fun label(id: String): String? = byId[id]?.label

    /** Старое числовое значение формы оценок → id фигуры. */
    fun legacyGradeShape(style: Int): String = when (style) {
        0 -> "circle"
        1 -> "square"
        else -> "cookie9"
    }
}
