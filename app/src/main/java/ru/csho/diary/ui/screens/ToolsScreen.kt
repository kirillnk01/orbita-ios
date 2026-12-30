package ru.csho.diary.ui.screens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import ru.csho.diary.ui.components.GradePill
import kotlin.math.ceil

import ru.csho.diary.ui.components.PillButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.csho.diary.core.FormatTools
import ru.csho.diary.ui.components.AppCard
import ru.csho.diary.ui.components.SectionHeader
import ru.csho.diary.ui.theme.pill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(navigate: (String) -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        "Инструменты",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader(title = "Учёба")
        ToolRow(
            left = ToolSpec(Icons.Rounded.Calculate, "Калькулятор", "Что нужно до цели", "calculator"),
            right = ToolSpec(Icons.Rounded.Insights, "Итоги и табель", "Четверть, триместр и год", "tabel"),
            navigate = navigate,
        )
        ToolRow(
            left = ToolSpec(
                Icons.Rounded.WorkspacePremium,
                "Генератор табеля",
                "Картинка для сторис, постов и мессенджеров",
                "report_generator",
            ),
            navigate = navigate,
        )
        ToolRow(
            left = ToolSpec(Icons.Rounded.Search, "Поиск", "Темы и домашка", "search"),
            right = ToolSpec(Icons.Rounded.EditNote, "Заметки", "Мысли и дела", "notes"),
            navigate = navigate,
        )
        ToolRow(
            left = ToolSpec(Icons.Rounded.Groups, "Учителя", "Заметки об учителях", "teachers"),
            right = ToolSpec(Icons.Rounded.Inventory2, "Архив", "Сохранённые срезы", "archive"),
            navigate = navigate,
        )

        SectionHeader(title = "Данные и настройки")
        ToolRow(
            left = ToolSpec(Icons.Rounded.Backup, "Резервная копия", "Экспорт и импорт", "backup"),
            right = ToolSpec(Icons.Rounded.Build, "Диагностика", "Сеть и логи", "diagnostics"),
            navigate = navigate,
        )
        ToolRow(
            left = ToolSpec(Icons.Rounded.Widgets, "Виджеты", "Расписание и оценки", "widgets"),
            right = ToolSpec(Icons.Rounded.CalendarMonth, "Каникулы", "Даты и обратный отсчёт", "holiday"),
            navigate = navigate,
        )

        Spacer(Modifier.height(12.dp))
        AppCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ) {
            Text(
                "Совет",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Долгое нажатие на аватар на главном экране открывает быстрые настройки приватности. " +
                    "Встряхните телефон, чтобы включить безопасный режим (если включено в настройках).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
        }
        Spacer(Modifier.height(96.dp))
        }
    }
}

private data class ToolSpec(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val route: String,
)

@Composable
private fun ToolRow(left: ToolSpec, right: ToolSpec? = null, navigate: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ToolCard(left, Modifier.weight(1f), wide = right == null) { navigate(left.route) }
        if (right != null) {
            ToolCard(right, Modifier.weight(1f)) { navigate(right.route) }
        }
    }
}

@Composable
private fun ToolCard(
    spec: ToolSpec,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    onClick: () -> Unit,
) {
    AppCard(modifier = modifier, onClick = onClick) {
        if (wide) {
            // Одиночная карточка — горизонтальная, как таблетки на референсе.
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                ru.csho.diary.ui.components.StickerBadge(
                    size = 46.dp,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        spec.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                androidx.compose.foundation.layout.Column {
                    Text(
                        spec.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Text(
                        spec.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
            return@AppCard
        }
        ru.csho.diary.ui.components.StickerBadge(
            size = 46.dp,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Icon(
                spec.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            spec.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Text(
            spec.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
        )
    }
}

@Composable
fun CalculatorScreen(navigateBack: () -> Unit) {
    var target by remember { mutableIntStateOf(5) }
    val virtual = remember { mutableStateListOf<Int>() }

    // Отдельный калькулятор без реальных оценок: считаем прогноз
    // по добавленным вручную отметкам, как в окне предмета.
    val current = 0.0
    val predicted = if (virtual.isNotEmpty()) virtual.sum().toDouble() / virtual.size else 0.0
    val threshold = target - 0.5
    val neededMarks = neededMarksToGoal(
        sum = virtual.sumOf { it.toDouble() },
        weight = virtual.size.toDouble(),
        target = target,
    )
    val predictedProgress by animateFloatAsState(
        targetValue = ((predicted - 2.0) / 3.0).coerceIn(0.0, 1.0).toFloat(),
        label = "calcPredicted",
    )
    val currentProgress by animateFloatAsState(
        targetValue = ((current - 2.0) / 3.0).coerceIn(0.0, 1.0).toFloat(),
        label = "calcCurrent",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding(),
    ) {
        ScreenTopBar("Калькулятор оценок", navigateBack)
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Что нужно для цели",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (virtual.isNotEmpty()) {
                        IconButton(onClick = { virtual.clear() }) {
                            Icon(
                                Icons.Outlined.RestartAlt,
                                contentDescription = "Сбросить оценки",
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 4, 3).forEach { mark ->
                        FilterChip(
                            selected = target == mark,
                            onClick = { target = mark },
                            shape = MaterialTheme.shapes.pill,
                            label = { Text("Цель $mark") },
                        )
                    }
                }

                CalcGoalScale(
                    current = current,
                    predicted = predicted,
                    target = threshold,
                    currentProgress = currentProgress,
                    predictedProgress = predictedProgress,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    CalcGoalLegend(
                        color = MaterialTheme.colorScheme.primary,
                        title = "Сейчас",
                        value = "—",
                    )
                    CalcGoalLegend(
                        color = MaterialTheme.colorScheme.tertiary,
                        title = "Прогноз",
                        value = if (virtual.isEmpty()) "—" else FormatTools.number(predicted, 2),
                    )
                    CalcGoalLegend(
                        color = MaterialTheme.colorScheme.secondary,
                        title = "Цель",
                        value = target.toString(),
                    )
                }
                Spacer(Modifier.height(8.dp))

                Text(
                    "Симуляция: добавьте оценки кнопками ниже",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(listOf(5, 4, 3, 2), key = { it }) { mark ->
                        FilterChip(
                            selected = false,
                            onClick = { virtual.add(mark) },
                            shape = MaterialTheme.shapes.pill,
                            label = {
                                Text(
                                    "+ $mark",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            },
                        )
                    }
                }

                if (virtual.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        virtual.forEach { mark ->
                            GradePill(value = mark, compact = true, modifier = Modifier.alpha(0.7f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Прогноз: " + FormatTools.number(predicted, 2),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    goalMessage(target = target, neededMarks = neededMarks),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

/** Шкала 2.0–5.0: прогноз и отметка цели. */
@Composable
private fun CalcGoalScale(
    current: Double,
    predicted: Double,
    target: Double,
    currentProgress: Float,
    predictedProgress: Float,
) {
    val scheme = MaterialTheme.colorScheme
    val targetProgress = ((target - 2.0) / 3.0).coerceIn(0.0, 1.0).toFloat()
    Column(Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
        ) {
            val trackHeight = 10.dp.toPx()
            val y = size.height / 2f
            val inset = 8.dp.toPx()
            val usable = (size.width - inset * 2).coerceAtLeast(1f)
            fun x(progress: Float) = inset + usable * progress

            drawLine(
                color = scheme.surfaceVariant,
                start = Offset(inset, y),
                end = Offset(inset + usable, y),
                strokeWidth = trackHeight,
                cap = StrokeCap.Round,
            )
            if (predicted > 0) {
                drawLine(
                    color = scheme.tertiary.copy(alpha = 0.45f),
                    start = Offset(inset, y),
                    end = Offset(x(predictedProgress), y),
                    strokeWidth = trackHeight,
                    cap = StrokeCap.Round,
                )
            }
            if (current > 0) {
                drawLine(
                    color = scheme.primary,
                    start = Offset(inset, y),
                    end = Offset(x(currentProgress), y),
                    strokeWidth = trackHeight,
                    cap = StrokeCap.Round,
                )
            }
            drawLine(
                color = scheme.secondary,
                start = Offset(x(targetProgress), y - 14.dp.toPx()),
                end = Offset(x(targetProgress), y + 14.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            if (predicted > 0) {
                drawCircle(
                    color = scheme.tertiary,
                    radius = 6.dp.toPx(),
                    center = Offset(x(predictedProgress), y),
                )
            }
            if (current > 0) {
                drawCircle(
                    color = scheme.primary,
                    radius = 7.dp.toPx(),
                    center = Offset(x(currentProgress), y),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("2", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            Text("3", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            Text("4", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            Text("5", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CalcGoalLegend(color: Color, title: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Column {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/** Минимальное число оценок [target], нужное для среднего не ниже `target - 0.5`. */
private fun neededMarksToGoal(sum: Double, weight: Double, target: Int): Int? {
    if (weight <= 0.0) return null
    val threshold = target - 0.5
    if (sum / weight >= threshold) return 0
    val step = target - threshold
    if (step <= 0.0) return null
    return ceil((threshold * weight - sum) / step).toInt().coerceAtLeast(1)
}

private fun goalMessage(target: Int, neededMarks: Int?): String = when {
    neededMarks == null -> "Добавьте хотя бы одну оценку — и посчитаем, сколько нужно до цели."
    neededMarks <= 0 -> "Цель достигнута! Средний балл уже тянет на $target."
    else -> "До цели $target осталось получить " +
        "${countWord(neededMarks)} ${markWord(target, neededMarks)}."
}

private fun countWord(count: Int): String = when (count) {
    1 -> "одну"
    2 -> "две"
    3 -> "три"
    4 -> "четыре"
    5 -> "пять"
    6 -> "шесть"
    7 -> "семь"
    8 -> "восемь"
    9 -> "девять"
    10 -> "десять"
    else -> count.toString()
}

private fun markWord(target: Int, count: Int): String {
    val forms = when (target) {
        5 -> Triple("пятёрку", "пятёрки", "пятёрок")
        4 -> Triple("четвёрку", "четвёрки", "четвёрок")
        3 -> Triple("тройку", "тройки", "троек")
        2 -> Triple("двойку", "двойки", "двоек")
        else -> Triple("оценку", "оценки", "оценок")
    }
    return FormatTools.plural(count, forms.first, forms.second, forms.third)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTopBar(title: String, onBack: () -> Unit, action: (@Composable () -> Unit)? = null) {
    TopAppBar(
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            // Круглая тональная кнопка «назад» как на референсах.
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", modifier = Modifier.size(20.dp))
            }
        },
        actions = { action?.invoke() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground,
        ),
        windowInsets = WindowInsets(0, 0, 0, 0),
    )
}
