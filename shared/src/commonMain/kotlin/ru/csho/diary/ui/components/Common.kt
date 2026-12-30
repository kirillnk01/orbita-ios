package ru.csho.diary.ui.components

import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.material.icons.rounded.School
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import kotlin.math.PI
import kotlin.math.cos
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import ru.csho.diary.platform.platformReadFile
import ru.csho.diary.core.DateTools
import ru.csho.diary.core.FormatTools
import ru.csho.diary.domain.model.AppSettings
import ru.csho.diary.domain.model.SyncState
import ru.csho.diary.ui.theme.GradeColors
import ru.csho.diary.ui.theme.GradeShapeMorph
import ru.csho.diary.ui.theme.LocalAppIconDark
import ru.csho.diary.ui.theme.LocalNewGradeBorders
import ru.csho.diary.ui.theme.LocalWallpaper
import ru.csho.diary.ui.theme.MorphPolygonShape
import ru.csho.diary.ui.theme.PopupScale
import ru.csho.diary.ui.theme.Spacing
import ru.csho.diary.ui.theme.pill

/**
 * Фон Material 3: строго один тон `colorScheme.background`.
 *
 * Здесь нет ни градиентов, ни свечений, ни размытия: поверхности читаются
 * только по тональным ступеням. Если пользователь выбрал обои, картинка
 * показывается под затемнением, но без blur.
 */
@Composable
fun AppBackground(settings: AppSettings) {
    val wallpaper = LocalWallpaper.current
    val scheme = MaterialTheme.colorScheme
    val bytes = remember(wallpaper.uri) {
        wallpaper.uri.takeIf { it.isNotBlank() }?.let { platformReadFile(it.removePrefix("avatar:")) }
    }
    Box(modifier = Modifier.fillMaxSize().background(scheme.background)) {
        if (bytes != null) {
            val blur = wallpaper.blur.coerceIn(0, 40)
            AsyncImage(
                model = bytes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.55f,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (blur > 0) Modifier.blur(blur.dp) else Modifier),
            )
            val dim = (wallpaper.dim / 100f).coerceIn(0.0f, 0.85f)
            Box(Modifier.fillMaxSize().background(scheme.background.copy(alpha = dim)))
        }
    }
}

@Composable
fun OfflineBanner(
    sync: SyncState,
    online: Boolean,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit,
) {
    val offline = !online || (!sync.syncing && sync.message.isNotBlank())
    val container by animateColorAsState(
        if (offline) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.secondaryContainer,
        label = "banner",
    )
    AnimatedVisibility(visible = offline || sync.syncing, modifier = modifier) {
        if (sync.syncing) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Обновляем данные…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Surface(
                color = container,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Офлайн-режим • Данные от ${DateTools.humanDateTime(sync.lastSyncAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        if (sync.message.isNotBlank()) {
                            Text(
                                sync.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                            )
                        }
                    }
                    TextButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Обновить")
                    }
                }
            }
        }
    }
}

@Composable
fun OnlinePill(sync: SyncState, online: Boolean) {
    val text = when {
        !online -> "офлайн"
        sync.syncing -> "синхронизация"
        else -> "онлайн"
    }
    val color = when {
        !online -> MaterialTheme.colorScheme.tertiary
        sync.syncing -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            )
        }
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    onLongClick: (() -> Unit)? = null,
    border: BorderStroke? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    // Каноническая карточка M3: плоская тональная поверхность, радиус
    // extraLarge (24–28 dp), внутренний отступ 20 dp. Без градиентов,
    // обводок и теней — карточка выделяется только тоном поверхности.
    // Исключение — акцентная рамка для карточек с новыми оценками.
    val shape = MaterialTheme.shapes.extraLarge
    // Плоская тональная поверхность и тонкая обводка: без тени, чтобы не
    // нагружать GPU на слабых устройствах.
    val effectiveBorder = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val base = modifier
        .clip(shape)
        .background(container)
        .then(
            if (effectiveBorder != null) {
                Modifier.border(effectiveBorder, shape)
            } else {
                Modifier
            },
        )
    val clickable = when {
        onClick != null && onLongClick != null -> base
            .pressScale(interaction, pressedScale = 0.96f)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
        onClick != null -> base.bounceClick(onClick = onClick)
        else -> base
    }
    Column(
        modifier = clickable
            .padding(20.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun StatTile(
    label: String,
    value: String,
    hint: String = "",
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(clickModifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        if (hint.isNotBlank()) {
            Text(
                hint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GradePill(
    value: Int,
    modifier: Modifier = Modifier,
    isNew: Boolean = false,
    compact: Boolean = false,
    /**
     * Идентификатор конкретной оценки. `LazyRow` переиспользует слоты по
     * индексу, поэтому состояние нажатия/анимации должно сбрасываться,
     * когда в слоте оказывается другая отметка (или тот же слот после
     * обновления данных).
     */
    stateKey: Any? = null,
    strikethrough: Boolean = false,
    onClick: (() -> Unit)? = null,
    /** Текст вместо числа: для нескольких оценок за урок — «4/4». */
    label: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    // Оценки — фиксированные яркие плашки с тёмной цифрой. Цвета не берутся
    // из палитры темы: в тёмной схеме контейнеры тусклые, и «4» выглядела
    // ярче остальных.
    val (container, content) = if (value in 1..5) {
        GradeColors.container(value) to GradeColors.onContainer(value)
    } else {
        scheme.surfaceVariant to scheme.onSurfaceVariant
    }
    // Минимальный размер плашки оценки — 44.dp (Material 3 touch target).
    val size = if (compact) 44.dp else 52.dp

    // Нажатие морфит «печеньку» в «цветочек» и обратно. Жест не
    // потребляет событие, поэтому клик по карточке-родителю сохраняется.
    var pressed by remember(stateKey) { mutableStateOf(false) }
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.45f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "gradePress",
    )
    // Форма из «Оформления»: печенька (по умолчанию), круг или квадрат.
    val shape = ru.csho.diary.ui.theme.LocalGradeShape.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onClick()
            },
        )
    } else {
        Modifier
    }

    val borders = LocalNewGradeBorders.current
    val shownText = label ?: value.toString()
    val multi = shownText.length > 1
    Box(
        modifier = modifier
            .then(if (multi) Modifier.height(size) else Modifier.size(size))
            .then(clickModifier)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            },
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (multi) Modifier.fillMaxHeight().widthIn(min = size)
                    else Modifier.fillMaxSize(),
                )
                .graphicsLayer {
                    val s = 1f - 0.06f * press
                    scaleX = s
                    scaleY = s
                }
                .then(
                    if (isNew && borders.highlightEnabled && borders.highlightColor.alpha > 0f) {
                        Modifier
                            .clip(shape)
                            .background(borders.highlightColor)
                            .padding(3.dp)
                    } else {
                        Modifier
                    },
                )
                .clip(shape)
                .background(container)
                .then(
                    if (isNew && borders.highlightEnabled) {
                        Modifier.border(
                            BorderStroke(borders.chipWidth, borders.highlightColor),
                            shape,
                        )
                    } else {
                        Modifier
                    },
                )
                .then(if (multi) Modifier.padding(horizontal = 6.dp) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                shownText,
                color = content,
                style = when {
                    multi && compact -> MaterialTheme.typography.labelMedium
                    multi -> MaterialTheme.typography.titleMedium
                    compact -> MaterialTheme.typography.labelLarge
                    else -> MaterialTheme.typography.titleLarge
                }.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                textDecoration = if (strikethrough) {
                    androidx.compose.ui.text.style.TextDecoration.LineThrough
                } else {
                    null
                },
            )
        }
    }
}

/** Палитра для настройки цветов новых оценок. */
val NewGradeColorOptions = listOf(
    0xFFE53935.toInt(),
    0xFFFB8C00.toInt(),
    0xFFFFB300.toInt(),
    0xFF43A047.toInt(),
    0xFF00897B.toInt(),
    0xFF1E88E5.toInt(),
    0xFF5E35B1.toInt(),
    0xFFD81B60.toInt(),
    0xFF546E7A.toInt(),
)

/** Ряд круглых образцов цвета с галочкой у выбранного. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewGradeColorPicker(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        NewGradeColorOptions.forEach { argb ->
            val isSelected = selected == argb
            val swatch = Color(argb)
            // Внешняя зона нажатия 48 dp, сам цветной кружок остаётся 36 dp.
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Выбрать цвет") { onSelect(argb) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface),
                                    CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (swatch.luminance() > 0.55f) Color(0xFF1A1A1A) else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Inbox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
fun Avatar(
    initials: String,
    modifier: Modifier = Modifier,
    size: Int = 44,
    imagePath: String = "",
) {
    val picture = remember(imagePath) {
        imagePath.takeIf { it.isNotBlank() }?.let { platformReadFile(it.removePrefix("avatar:")) }
    }
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        if (picture != null) {
            coil3.compose.AsyncImage(
                model = picture,
                contentDescription = "Аватар",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val fontSize = with(LocalDensity.current) { (size.dp * 0.36f).toSp() }
            Text(
                initials.ifBlank { "Ц" },
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = fontSize),
            )
        }
    }
}

@Composable
fun BarChart(
    values: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    maxValue: Double = 5.0,
    accent: Color = MaterialTheme.colorScheme.primary,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    barHeight: androidx.compose.ui.unit.Dp = 14.dp,
) {
    if (values.isEmpty()) return
    val shown = values.take(12)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.bodySmall
    // Подписи измеряются тем же стилем и с тем же ограничением, что и
    // реальный Text. Колонка получает ровно измеренную ширину, поэтому
    // длинные предметы переносятся на вторую строку и не обрезаются.
    val maxLabelWidthPx = with(density) { 150.dp.roundToPx() }
    val widestLabelPx = remember(shown, labelStyle, maxLabelWidthPx, density) {
        shown.maxOfOrNull { (label, _) ->
            measurer.measure(
                text = AnnotatedString(label),
                style = labelStyle,
                maxLines = 2,
                overflow = TextOverflow.Clip,
                softWrap = true,
                constraints = Constraints(maxWidth = maxLabelWidthPx),
            ).size.width
        } ?: 0
    }
    val labelWidth = (with(density) { widestLabelPx.toDp() } + 2.dp).coerceIn(72.dp, 150.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        shown.forEach { (label, value) ->
            val fraction = (value / maxValue).coerceIn(0.0, 1.0).toFloat()
            val animated by animateFloatAsState(fraction, label = "bar-$label")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = labelStyle,
                    color = labelColor,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.width(labelWidth),
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight)
                        .clip(MaterialTheme.shapes.pill)
                        .background(trackColor),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animated)
                            .fillMaxHeight()
                            .clip(MaterialTheme.shapes.pill)
                            .background(accent),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    if (value > 0) FormatTools.number(value, 1) else "—",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (value > 0) accent else labelColor.copy(alpha = 0.55f),
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(34.dp),
                )
            }
        }
    }
}

@Composable
fun DonutChart(
    segments: List<Pair<String, Pair<Int, Color>>>,
    centerTitle: String,
    centerValue: String,
    modifier: Modifier = Modifier,
) {
    val visible = segments.filter { it.second.first > 0 }
    val total = visible.sumOf { it.second.first }.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
                // Зазор задаём углом и рисуем торцами Butt: круглые торцы
                // выходили за сектор и перекрывали соседние дуги.
                val gap = if (visible.size > 1) 3f else 0f
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                var start = -90f
                visible.forEach { (_, data) ->
                    val sweep = data.first.toFloat() / total * 360f
                    drawArc(
                        color = data.second,
                        startAngle = start + gap / 2f,
                        sweepAngle = (sweep - gap).coerceAtLeast(0.5f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt),
                    )
                    start += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centerValue, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(centerTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            segments.forEach { (label, data) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(data.second),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "$label • ${data.first}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    strokeWidth: Int = 10,
    content: @Composable () -> Unit = {},
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
fun SmallPill(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Surface(
        color = color,
        shape = MaterialTheme.shapes.pill,
        modifier = modifier,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            color = contentColor,
        )
    }
}

@Composable
fun LoadingBlock(modifier: Modifier = Modifier, text: String = "Загружаем данные…") {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Таблетка-кнопка на тональной заливке — как кнопки на референсах.
 * Заменяет обводку на заливку: на тёмных карточках контур почти не виден.
 */
@Composable
fun PillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.pill,
    content: @Composable RowScope.() -> Unit,
) {
    // Primary CTA: сплошная заливка primary, чтобы отличалась от тональных
    // secondary-кнопок и активных фильтров.
    val container = MaterialTheme.colorScheme.primary
    val label = MaterialTheme.colorScheme.onPrimary
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(container.copy(alpha = if (enabled) 1f else 0.45f))
            .bounceClick(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val rowScope = this
        CompositionLocalProvider(LocalContentColor provides label) {
            rowScope.content()
        }
    }
}


/** Диалог с тем же масштабом интерфейса, что выбран в «Оформлении». */
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { PopupScale { confirmButton() } },
        modifier = modifier,
        dismissButton = dismissButton?.let { slot -> { PopupScale { slot() } } },
        icon = icon?.let { slot -> { PopupScale { slot() } } },
        title = title?.let { slot -> { PopupScale { slot() } } },
        text = text?.let { slot -> { PopupScale { slot() } } },
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = tonalElevation,
        properties = properties,
    )
}

/** Цвет среднего балла по единой шкале оценок (учитывает светлую/тёмную тему). */
@Composable
fun averageGradeColor(average: Double): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return GradeColors.average(average, dark)
}

/**
 * Иконка «Орбиты»: книга на волнистой звезде.
 * Светлый и тёмный варианты совпадают с иконкой приложения.
 */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    darkOverride: Boolean? = null,
) {
    val dark = darkOverride ?: LocalAppIconDark.current
    val bg = if (dark) Color(0xFF1A1530) else Color(0xFFE9DFFF)
    val badge = if (dark) Color(0xFF3D2A69) else Color(0xFFC7B0FF)
    val book = if (dark) Color(0xFFD8CCFF) else Color(0xFF3B1E6E)
    val spine = if (dark) Color(0xFFB9A8E8) else Color(0xFF2C1356)
    val accent = if (dark) Color(0xFF432A78) else Color(0xFFD8CCFF)
    Canvas(
        modifier = modifier
            .size(size)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(size * 0.24f)),
    ) {
        val w = this.size.width
        val h = this.size.height
        drawRect(color = bg)
        // Волнистая звезда-подложка: полярная кривая с восемью лепестками.
        val badgePath = Path()
        val cx = w * 0.5f
        val cy = h * 0.5f
        val baseRadius = w * 0.305f
        val amplitude = w * 0.052f
        val steps = 96
        for (i in 0..steps) {
            val angle = (i.toDouble() / steps) * 2.0 * PI
            val radius = baseRadius + amplitude * kotlin.math.cos(8.0 * angle).toFloat()
            val x = cx + radius * kotlin.math.cos(angle).toFloat()
            val y = cy + radius * kotlin.math.sin(angle).toFloat()
            if (i == 0) badgePath.moveTo(x, y) else badgePath.lineTo(x, y)
        }
        badgePath.close()
        drawPath(badgePath, badge)
        // Книга: скруглённый прямоугольник с более тёмным корешком.
        val left = w * 0.30f
        val top = h * 0.29f
        val bookWidth = w * 0.40f
        val bookHeight = h * 0.43f
        val bookRadius = w * 0.06f
        val bookPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = left,
                    top = top,
                    right = left + bookWidth,
                    bottom = top + bookHeight,
                    cornerRadius = CornerRadius(bookRadius, bookRadius),
                ),
            )
        }
        drawPath(bookPath, book)
        clipPath(bookPath) {
            drawRect(
                color = spine,
                topLeft = Offset(left, top),
                size = Size(w * 0.065f, bookHeight),
            )
        }
        // Верхняя плашка-закладка и нижний срез страниц.
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.438f, h * 0.345f),
            size = Size(w * 0.15f, h * 0.034f),
            cornerRadius = CornerRadius(w * 0.017f, w * 0.017f),
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.335f, h * 0.665f),
            size = Size(w * 0.33f, h * 0.03f),
            cornerRadius = CornerRadius(w * 0.015f, w * 0.015f),
        )
    }
}


suspend fun graphicsLayerPng(layer: androidx.compose.ui.graphics.layer.GraphicsLayer): ByteArray? = runCatching {
    val image = layer.toImageBitmap()
    val map = image.toPixelMap()
    val pixels = IntArray(map.width * map.height) { i ->
        map[i % map.width, i / map.width].toArgb()
    }
    ru.csho.diary.platform.platformEncodePng(map.width, map.height, pixels)
}.getOrNull()
