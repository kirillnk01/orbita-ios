package ru.csho.diary.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

class WaveShape(private val petals: Int, private val amp: Double) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width / 2f
        val ry = size.height / 2f
        val path = Path()
        val steps = 240
        for (i in 0..steps) {
            val t = i.toDouble() / steps * 2 * PI
            val r = 1.0 - amp * (0.5 + 0.5 * cos(petals * t))
            val x = cx + (rx * r * cos(t)).toFloat()
            val y = cy + (ry * r * sin(t)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

class SuperEllipseShape(private val p: Double) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width / 2f
        val ry = size.height / 2f
        val path = Path()
        val steps = 240
        for (i in 0..steps) {
            val t = i.toDouble() / steps * 2 * PI
            val c = cos(t)
            val s = sin(t)
            val x = sign(c) * abs(c).pow(2.0 / p)
            val y = sign(s) * abs(s).pow(2.0 / p)
            val px = cx + (rx * x).toFloat()
            val py = cy + (ry * y).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Форма-морф между «печенькой» и «цветком» (совместимость с эталонным API). */
class MorphPolygonShape(
    private val morph: Any,
    private val percentage: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val p = percentage.coerceIn(0f, 1f).toDouble()
        val amp = 0.06 + 0.26 * p
        return WaveShape(petals = 6, amp = amp).createOutline(size, layoutDirection, density)
    }
}

object GradeShapeMorph {
    val morph: Any by lazy { "cookie-flower" }
}

object ExpressiveShapes {
    private val cookie = WaveShape(petals = 9, amp = 0.12)
    private val circle = WaveShape(petals = 1, amp = 0.0)
    private val squircle = SuperEllipseShape(p = 4.0)
    private val flower = WaveShape(petals = 6, amp = 0.22)

    fun byId(id: String): Shape = when (id) {
        "circle" -> circle
        "squircle" -> squircle
        "flower" -> flower
        "none" -> circle
        else -> cookie
    }

    val options = listOf(
        "cookie" to "Печенье",
        "flower" to "Цветок",
        "squircle" to "Квадрат",
        "circle" to "Круг",
        "none" to "Нет",
    )
}
