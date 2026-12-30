package ru.csho.diary.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.csho.diary.domain.model.AppSettings
import ru.csho.diary.ui.AppViewModel
import ru.csho.diary.ui.components.AppCard
import ru.csho.diary.ui.components.AppLogo
import ru.csho.diary.ui.components.bounceClick
import ru.csho.diary.ui.theme.OnAccent
import ru.csho.diary.ui.theme.Palettes
import ru.csho.diary.ui.theme.Spacing
import ru.csho.diary.ui.theme.accentPresets

private const val STEP_COUNT = 3

/**
 * Онбординг из трёх шагов: приветствие, оформление и готово.
 * Вход через Госуслуги выполняется на следующем экране — LoginScreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    vm: AppViewModel,
    onDone: () -> Unit,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var direction by rememberSaveable { mutableIntStateOf(1) }

    fun go(next: Int) {
        direction = if (next >= step) 1 else -1
        step = next.coerceIn(0, STEP_COUNT - 1)
    }

    fun finish() {
        onDone()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.screen, vertical = Spacing.m),
    ) {
        // Шапка и индикатор шагов.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Орбита",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    "Шаг ${step + 1} из $STEP_COUNT",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(STEP_COUNT) { index ->
                    Box(
                        modifier = Modifier
                            .size(width = if (index == step) 22.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (index <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.l))

        AnimatedContent(
            targetState = step,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            transitionSpec = {
                val dir = direction
                (
                    slideInHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) { width -> dir * width / 3 } + fadeIn()
                    ) togetherWith (
                    slideOutHorizontally { width -> -dir * width / 4 } + fadeOut()
                    )
            },
            label = "onboardingStep",
        ) { current ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                when (current) {
                    0 -> WelcomeStep(
                        settings = settings,
                        onUpdate = { block -> vm.update(block) },
                    )
                    1 -> OnboardingAppearanceStep(
                        settings = settings,
                        onUpdate = { block -> vm.update(block) },
                    )
                    else -> FinishStep()
                }
            }
        }

        // Нижняя панель действий: Приветствие → Оформление → Готово.
        Spacer(Modifier.height(Spacing.m))
        when (step) {
            0 -> PrimaryOnboardingButton(
                text = "Начать",
                onClick = { go(1) },
            )
            1 -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                PrimaryOnboardingButton(
                    text = "Далее",
                    onClick = { go(2) },
                )
                TextButton(
                    onClick = { go(0) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Назад") }
            }
            else -> PrimaryOnboardingButton(
                text = "Продолжить",
                onClick = { finish() },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingAppearanceStep(
    settings: AppSettings,
    onUpdate: (suspend (ru.csho.diary.data.settings.SettingsRepository) -> Unit) -> Unit,
) {
    StepTitle(
        "Оформление",
        "Выберите тему, цвет, шрифт и иконку. Всё можно изменить позже.",
    )
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Крупный шрифт", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Увеличить текст и элементы интерфейса",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.uiScale == 2,
                onCheckedChange = { enabled -> onUpdate { it.setUiScale(if (enabled) 2 else 1) } },
            )
        }
    }
    Text("Тема", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf(0 to "Системная", 1 to "Тёмная", 2 to "Светлая").forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = settings.themeMode == value,
                onClick = { onUpdate { it.setThemeMode(value) } },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                label = {
                    Text(
                        label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
            )
        }
    }
    Text("Шрифт", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        listOf(0 to "Обычный", 1 to "С засечками", 2 to "Моноширинный", 3 to "Свободный").forEach { (value, label) ->
            FilterChip(
                selected = settings.fontStyle == value,
                onClick = { onUpdate { it.setFont(value) } },
                shape = CircleShape,
                label = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
            )
        }
    }
    Text("Цвет", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        accentPresets.forEach { preset ->
            val selected = Palettes.forSeed(settings.accentSeed).id ==
                Palettes.forSeed(preset.seed.toArgb()).id
            Column(
                modifier = Modifier
                    .width(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .selectable(
                        selected = selected,
                        onClick = {
                            onUpdate {
                                it.setAccent(preset.seed.toArgb())
                                it.setDynamicColor(false)
                            }
                        },
                        role = Role.RadioButton,
                    )
                    .padding(vertical = Spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else androidx.compose.ui.graphics.Color.Transparent,
                        )
                        .then(
                            if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(preset.seed),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = OnAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    preset.name,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Text("Иконка приложения", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        OnboardingIconOption(
            title = "Светлая",
            dark = false,
            selected = !settings.appIconDark,
            onClick = { onUpdate { it.setAppIconDark(false) } },
            modifier = Modifier.weight(1f),
        )
        OnboardingIconOption(
            title = "Тёмная",
            dark = true,
            selected = settings.appIconDark,
            onClick = { onUpdate { it.setAppIconDark(true) } },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun OnboardingIconOption(
    title: String,
    dark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) scheme.primary.copy(alpha = 0.12f) else scheme.surfaceContainerLow)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) scheme.primary else scheme.outlineVariant,
                shape = RoundedCornerShape(20.dp),
            )
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(vertical = Spacing.m, horizontal = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppLogo(size = 64.dp, darkOverride = dark)
        Spacer(Modifier.height(Spacing.xs))
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun PrimaryOnboardingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .bounceClick(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun StepTitle(title: String, subtitle: String) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
    )
    Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun WelcomeStep(
    settings: AppSettings,
    onUpdate: (suspend (ru.csho.diary.data.settings.SettingsRepository) -> Unit) -> Unit,
) {
    Spacer(Modifier.height(Spacing.s))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Крупный шрифт", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Увеличить текст и элементы интерфейса",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.uiScale == 2,
                onCheckedChange = { enabled -> onUpdate { it.setUiScale(if (enabled) 2 else 1) } },
            )
        }
    }
    Spacer(Modifier.height(Spacing.s))
    AppLogo(size = 104.dp)
    StepTitle(
        "Привет, это Орбита",
        "Быстрый, локальный и приватный клиент электронного дневника.",
    )
    AppCard(modifier = Modifier.fillMaxWidth()) {
        listOf(
            "Без рекламы и трекеров",
            "Работает офлайн: оценки, расписание и домашка всегда под рукой",
            "Демо-режим для просмотра без аккаунта",
            "Тёмная тема, свой акцент и виджеты",
        ).forEach { line ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(Spacing.s))
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    Text(
        "«Орбита» — неофициальный клиент для работы с электронным дневником ЦШО (edu.orb.ru). " +
            "Приложение не связано с оператором системы.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FinishStep() {
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }
    Spacer(Modifier.height(Spacing.xxl))
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(80.dp),
            )
        }
    }
    Spacer(Modifier.height(Spacing.l))
    Text(
        "Всё готово!",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        "Приятного пользования",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        "Осталось войти в дневник или включить демо-режим. Настройки всегда можно изменить в разделе «Профиль».",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
