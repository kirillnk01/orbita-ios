package ru.csho.diary.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Типографика эталона Material 3 Expressive: крупные тяжёлые заголовки с
 * плотным трекингом, спокойный основной текст и подписи в label.
 * Цифры везде табличные (tnum), чтобы оценки и время не «прыгали».
 */
fun appTypography(style: Int): Typography {
    val base = baseTypography()
    val family = when (style) {
        1 -> FontFamily.Serif
        2 -> FontFamily.Monospace
        else -> null
    }
    val typed = if (family == null) base else base.withFamily(family)
    return if (style == 3) typed.withComfortableSpacing() else typed
}

private fun baseTypography(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(
            fontSize = 56.sp,
            lineHeight = 60.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.5).sp,
            fontFeatureSettings = "tnum",
        ),
        displayMedium = base.displayMedium.copy(
            fontSize = 45.sp,
            lineHeight = 50.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.2).sp,
            fontFeatureSettings = "tnum",
        ),
        displaySmall = base.displaySmall.copy(
            fontSize = 36.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.8).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineLarge = base.headlineLarge.copy(
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineMedium = base.headlineMedium.copy(
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineSmall = base.headlineSmall.copy(
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            fontFeatureSettings = "tnum",
        ),
        titleLarge = base.titleLarge.copy(
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
            fontFeatureSettings = "tnum",
        ),
        titleMedium = base.titleMedium.copy(
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
        ),
        titleSmall = base.titleSmall.copy(
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
        ),
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = "tnum"),
        bodyMedium = base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum"),
        bodySmall = base.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp, fontFeatureSettings = "tnum"),
        labelLarge = base.labelLarge.copy(
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.sp,
            fontFeatureSettings = "tnum",
        ),
        labelMedium = base.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp, fontFeatureSettings = "tnum"),
        labelSmall = base.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp, fontFeatureSettings = "tnum"),
    )
}

private fun Typography.withFamily(family: FontFamily): Typography = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

private fun Typography.withComfortableSpacing(): Typography = copy(
    bodyLarge = bodyLarge.copy(lineHeight = 26.sp, letterSpacing = 0.3.sp),
    bodyMedium = bodyMedium.copy(lineHeight = 23.sp, letterSpacing = 0.2.sp),
    bodySmall = bodySmall.copy(lineHeight = 19.sp, letterSpacing = 0.2.sp),
    titleLarge = titleLarge.copy(letterSpacing = 0.2.sp),
    titleMedium = titleMedium.copy(letterSpacing = 0.15.sp),
)

val MonoText = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.sp,
)

/**
 * Крупные цифры с референсов (таймеры, время урока, средний балл).
 */
val NumeralsDisplay = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Black,
    fontSize = 40.sp,
    lineHeight = 42.sp,
    letterSpacing = (-1.4).sp,
    fontFeatureSettings = "tnum",
)

val NumeralsMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 26.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.8).sp,
    fontFeatureSettings = "tnum",
)
