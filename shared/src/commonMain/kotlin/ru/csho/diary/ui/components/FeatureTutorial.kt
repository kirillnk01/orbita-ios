package ru.csho.diary.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.csho.diary.ui.theme.pill

/**
 * Реестр «якорей» для интерактивного обучения: экраны помечают элементы
 * модификатором [tutorialAnchor], а оверлей в корне приложения читает их
 * границы в координатах окна и подсвечивает нужную область.
 */
object TutorialAnchors {
    val rects = mutableStateMapOf<String, Rect>()
}

/** Помечает элемент как цель подсказки. Ключи общие для экранов и оверлея. */
fun Modifier.tutorialAnchor(key: String): Modifier = composed {
    DisposableEffect(key) {
        onDispose { TutorialAnchors.rects.remove(key) }
    }
    onGloballyPositioned { coordinates ->
        TutorialAnchors.rects[key] = coordinates.boundsInRoot()
    }
}

/** Один шаг обучения: якорь, текст и сторона, с которой показывать карточку. */
data class TutorialPage(
    val anchor: String,
    val text: String,
    val cardAbove: Boolean = false,
)

/**
 * Оверлей обучение (Spotlight Coach Marks): затемняет экран, подсвечивает
 * целевую область, показывает анимированную стрелку и карточку-подсказку.
 */
@Composable
fun FeatureTutorialOverlay(
    pages: List<TutorialPage>,
    pageIndex: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val page = pages.getOrNull(pageIndex) ?: return
    val target = TutorialAnchors.rects[page.anchor] ?: return
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val infinite = rememberInfiniteTransition(label = "tutorialArrow")
    val arrowBob by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "arrowBob",
    )
    val isLast = pageIndex >= pages.lastIndex

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Блокируем любые нажатия к экрану под подсказкой: во время
        // обучения элементы интерфейса не должны срабатывать.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                },
        )
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val screenWidthPx = with(density) { screenWidth.toPx() }
        val screenHeightPx = with(density) { screenHeight.toPx() }
        val holePad = 6.dp
        val padPx = with(density) { holePad.toPx() }
        val hole = Rect(
            left = (target.left - padPx).coerceIn(0f, screenWidthPx),
            top = (target.top - padPx).coerceIn(0f, screenHeightPx),
            right = (target.right + padPx).coerceIn(0f, screenWidthPx),
            bottom = (target.bottom + padPx).coerceIn(0f, screenHeightPx),
        )
        // Якорь вне экрана (например, ушёл под нижнюю панель): не рисуем
        // пустую «дырку» и не ставим карточку над невидимой целью.
        if (hole.width < 1f || hole.height < 1f) return@BoxWithConstraints

        // Затемнение с «дыркой» под целевой элемент.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = 20.dp.toPx()
            val path = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                addRoundRect(
                    RoundRect(
                        rect = Rect(hole.left, hole.top, hole.right, hole.bottom),
                        cornerRadius = CornerRadius(radius, radius),
                    ),
                )
            }
            drawPath(path, Color.Black.copy(alpha = 0.65f))
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(hole.left, hole.top),
                size = Size(hole.right - hole.left, hole.bottom - hole.top),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        val holeCenterPx = hole.center.y
        val showAbove = page.cardAbove || holeCenterPx > screenHeightPx * 0.55f
        val cardWidth = (screenWidth - 32.dp).coerceAtMost(420.dp)
        val holeTopDp = with(density) { hole.top.toDp() }
        val holeBottomDp = with(density) { hole.bottom.toDp() }
        val arrowSize = 30.dp

        if (showAbove) {
            val cardY = (holeTopDp - 190.dp).coerceAtLeast(16.dp)
            TutorialArrow(
                pointingDown = true,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = ((screenWidth - arrowSize) / 2),
                        y = (holeTopDp - 36.dp).coerceAtLeast(0.dp),
                    )
                    .graphicsLayer { translationY = arrowBob },
            )
            TutorialCard(
                page = page,
                index = pageIndex,
                total = pages.size,
                isLast = isLast,
                onNext = onNext,
                onSkip = onSkip,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 16.dp, y = cardY)
                    .width(cardWidth),
            )
        } else {
            val cardY = (holeBottomDp + 46.dp)
            TutorialArrow(
                pointingDown = false,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = ((screenWidth - arrowSize) / 2),
                        y = holeBottomDp + 4.dp,
                    )
                    .graphicsLayer { translationY = arrowBob },
            )
            TutorialCard(
                page = page,
                index = pageIndex,
                total = pages.size,
                isLast = isLast,
                onNext = onNext,
                onSkip = onSkip,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = 16.dp,
                        y = cardY.coerceAtMost((screenHeight - 200.dp).coerceAtLeast(16.dp)),
                    )
                    .width(cardWidth),
            )
        }
    }
}

@Composable
private fun TutorialArrow(
    pointingDown: Boolean,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = if (pointingDown) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
            .size(30.dp)
            .padding(4.dp),
    )
}

@Composable
private fun TutorialCard(
    page: TutorialPage,
    index: Int,
    total: Int,
    isLast: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 8.dp,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                "Шаг ${index + 1} из $total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.size(6.dp))
            Text(
                page.text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.size(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onSkip,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                ) {
                    Text(
                        "Пропустить обучение",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    onClick = onNext,
                    shape = MaterialTheme.shapes.pill,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        if (isLast) "Понятно" else "Далее",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
