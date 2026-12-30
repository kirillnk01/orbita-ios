package ru.csho.diary.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.csho.diary.R
import ru.csho.diary.domain.model.AppSettings

val LocalWallpaper = staticCompositionLocalOf { WallpaperStyle() }

/** Радиус карточек эталона: 16, 28 или 40 dp. */
val LocalCorner = compositionLocalOf { 28.dp }

/**
 * Форма плашек оценок. По умолчанию — «печенька», как в эталоне.
 * В «Оформлении» можно выбрать круг или скруглённый квадрат.
 */
val LocalGradeShape = staticCompositionLocalOf<Shape> { RoundedPolygonShape(MaterialShapes.Cookie9Sided) }

/** Форма карточек-виджетов на главной. null — обычная скруглённая карточка. */
val LocalWidgetShape = staticCompositionLocalOf<Shape?> { null }

/** Выделение новых оценок: общий ореол/рамка чипов и обводка карточек предметов. */
data class NewGradeBorders(
    val highlightEnabled: Boolean = true,
    val chipWidth: Dp = 2.dp,
    val cardEnabled: Boolean = false,
    val cardWidth: Dp = 2.dp,
    val highlightColor: Color = Color(0xFFFFB300),
    val cardColor: Color = Color(0xFFE53935),
)

val LocalNewGradeBorders = compositionLocalOf { NewGradeBorders() }

/** Тёмная иконка приложения: выбрана вручную в «Оформлении». */
val LocalAppIconDark = compositionLocalOf { false }

/** Готовая PNG-иконка «Орбита» под выбранную иконку приложения. */
@Composable
fun appLogoResource(): Int =
    if (LocalAppIconDark.current) R.drawable.ic_orbita_dark else R.drawable.ic_orbita_light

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

/**
 * Собирает Material 3 тему по правилам эталона:
 * 1. динамическая палитра Android 12+ (если включена);
 * 2. одна из 11 явных палитр эталона;
 * 3. AMOLED-вариант тёмной схемы;
 * 4. формы 16/28/40 dp и базовая типографика M3.
 */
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
    val context = LocalContext.current
    val dynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val amoled = settings.amoled && dark
    val scheme = when {
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        else -> appColorScheme(settings.accentSeed, dark, amoled)
    }

    val typography = appTypography(settings.fontStyle)
    val baseDensity = LocalDensity.current
    val scale = uiScaleFactor(settings.uiScale)
    val selectedGradeShape = ShapeLibrary.shape(settings.gradeShapeId) ?: gradeShape(settings.gradeShape)

    CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density * scale, baseDensity.fontScale),
        LocalWallpaper provides WallpaperStyle(
            uri = if (settings.wallpaperUri.isNotBlank()) settings.wallpaperUri else "",
            blur = settings.wallpaperBlur,
            dim = settings.wallpaperDim,
        ),
        LocalCorner provides cornerDp(settings.cornerStyle),
        LocalGradeShape provides selectedGradeShape,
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
            // Корневой провайдер контентных цветов: экраны строятся на прозрачных
            // Scaffold/Box без Surface, поэтому без этого значения локальный
            // contentColor остаётся чёрным и ломает тёмную тему.
            CompositionLocalProvider(
                LocalContentColor provides scheme.onBackground,
                LocalTextStyle provides typography.bodyMedium,
            ) {
                content()
            }
        }
    }
}
