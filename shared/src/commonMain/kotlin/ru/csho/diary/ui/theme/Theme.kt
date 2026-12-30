package ru.csho.diary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.csho.diary.domain.model.AppSettings

val LocalWallpaper = staticCompositionLocalOf { WallpaperStyle() }

/** Базовый системный масштаб и выбранный масштаб интерфейса. */
val LocalBaseDensity = staticCompositionLocalOf { Density(1f) }
val LocalUiScale = staticCompositionLocalOf { 1f }

/**
 * Применяет выбранный масштаб интерфейса внутри всплывающих окон.
 * Диалоги, шторки и меню создают своё окно и не наследуют LocalDensity темы.
 */
@Composable
fun PopupScale(content: @Composable () -> Unit) {
    val scale = LocalUiScale.current
    val base = LocalBaseDensity.current
    // В крупном режиме текст внутри окон растёт чуть сильнее самих элементов.
    val fontBoost = if (scale > 1f) 1.1f else 1f
    CompositionLocalProvider(
        LocalDensity provides Density(base.density * scale, base.fontScale * fontBoost),
        content = content,
    )
}

val LocalCorner = compositionLocalOf { 28.dp }
val LocalGradeShape = staticCompositionLocalOf<Shape> { WaveShape(petals = 8, amp = 0.10) }

/** Выбрана ли тёмная иконка приложения (влияет на иконку внутри приложения). */
val LocalAppIconDark = staticCompositionLocalOf { false }

/** Единое выделение новых оценок: цветной ореол и рамка чипов, рамка карточек. */
data class NewGradeBorders(
    val highlightEnabled: Boolean = true,
    val chipWidth: Dp = 2.dp,
    val cardEnabled: Boolean = false,
    val cardWidth: Dp = 2.dp,
    val highlightColor: Color = Color(0xFFFFB300),
    val cardColor: Color = Color(0xFFE53935),
)

val LocalNewGradeBorders = compositionLocalOf { NewGradeBorders() }

fun gradeShape(style: Int): Shape = when (style) {
    0 -> CircleShape
    1 -> RoundedCornerShape(16.dp)
    else -> WaveShape(petals = 8, amp = 0.10)
}

fun cornerDp(style: Int): Dp = when (style) {
    0 -> 16.dp
    2 -> 40.dp
    else -> 28.dp
}

/** Масштаб интерфейса: 0 — мелкий, 1 — обычный, 2 — крупный. */
fun uiScaleFactor(style: Int): Float = when (style) {
    0 -> 0.9f
    2 -> 1.15f
    else -> 1.0f
}

data class WallpaperStyle(
    val uri: String = "",
    val blur: Int = 12,
    val dim: Int = 20,
)

@Composable
fun CshoTheme(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val dark = when (settings.themeMode) {
        1 -> true
        2 -> false
        else -> isSystemInDarkTheme()
    }
    val amoled = settings.amoled && dark
    val scheme = appColorScheme(settings.accentSeed, dark, amoled)
    val typography = appTypography(settings.fontStyle)
    val baseDensity = LocalDensity.current
    val scale = uiScaleFactor(settings.uiScale)
    CompositionLocalProvider(
        LocalBaseDensity provides baseDensity,
        LocalUiScale provides scale,
        LocalDensity provides Density(baseDensity.density * scale, baseDensity.fontScale),
        LocalWallpaper provides WallpaperStyle(
            uri = settings.wallpaperUri,
            blur = settings.wallpaperBlur,
            dim = settings.wallpaperDim,
        ),
        LocalCorner provides cornerDp(settings.cornerStyle),
        LocalGradeShape provides gradeShape(settings.gradeShape),
        LocalAppIconDark provides settings.appIconDark,
        LocalNewGradeBorders provides NewGradeBorders(
            highlightEnabled = settings.newGradeHighlightEnabled,
            chipWidth = settings.newGradeChipBorderWidthDp.dp,
            cardEnabled = settings.newGradeCardBorderEnabled,
            cardWidth = settings.newGradeCardBorderWidthDp.dp,
            highlightColor = Color(settings.newGradeHighlightColor),
            cardColor = Color(settings.newGradeCardBorderColor),
        ),
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = appShapes(settings.cornerStyle),
        ) {
            CompositionLocalProvider(
                LocalContentColor provides scheme.onBackground,
                LocalTextStyle provides typography.bodyMedium,
            ) {
                content()
            }
        }
    }
}
