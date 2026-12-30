package ru.csho.diary.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.csho.diary.ui.AppViewModel
import ru.csho.diary.ui.auth.EsiaScreen
import ru.csho.diary.ui.components.AppCard
import ru.csho.diary.ui.components.AppLogo
import ru.csho.diary.ui.components.PillButton
import ru.csho.diary.ui.components.bounceClick
import ru.csho.diary.ui.theme.Spacing

private const val STEP_COUNT = 3

/**
 * Онбординг из трёх шагов: знакомство, вход через Госуслуги, готово.
 * Остальные настройки (тема, иконка, уведомления, PIN) доступны в «Ещё».
 */
@Composable
fun OnboardingScreen(
    vm: AppViewModel,
    onDone: () -> Unit,
) {
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var consent by rememberSaveable { mutableStateOf(false) }
    var token by rememberSaveable { mutableStateOf("") }
    var showToken by rememberSaveable { mutableStateOf(false) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showEsia by remember { mutableStateOf(false) }

    fun go(next: Int) {
        step = next.coerceIn(0, STEP_COUNT - 1)
    }

    if (showEsia) {
        EsiaScreen(
            vm = vm,
            onClose = { showEsia = false },
            onFailed = { authError = it },
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.screen, vertical = Spacing.m),
    ) {
        // Шапка и индикатор из трёх шагов.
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
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(STEP_COUNT) { index ->
                    Box(
                        modifier = Modifier
                            .size(width = if (index == step) 24.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (index <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                    )
                }
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { current ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                when (current) {
                    0 -> WelcomeStep()
                    1 -> AuthStep(
                        accountsCount = accounts.size,
                        consent = consent,
                        onConsent = { consent = it },
                        onShowPrivacy = { showPrivacy = true },
                        onEsia = {
                            authError = null
                            showEsia = true
                        },
                        token = token,
                        onToken = { token = it },
                        showToken = showToken,
                        onToggleToken = { showToken = !showToken },
                        loading = authLoading,
                        error = authError,
                        onTokenLogin = {
                            if (!authLoading) {
                                authLoading = true
                                authError = null
                                scope.launch {
                                    val outcome = vm.loginManually(token, "", "")
                                    authLoading = false
                                    if (outcome.account == null) {
                                        authError = outcome.error ?: "Не удалось войти по токену"
                                    }
                                }
                            }
                        },
                        onDemo = {
                            authError = null
                            vm.startLocalDemo { message -> authError = message }
                        },
                    )
                    else -> FinishStep(accountsCount = accounts.size)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step > 0) {
                TextButton(onClick = { go(step - 1) }) { Text("Назад") }
            }
            Spacer(Modifier.weight(1f))
            when (step) {
                0 -> PrimaryOnboardingButton(
                    text = "Далее",
                    onClick = { go(1) },
                    modifier = Modifier.width(200.dp),
                )
                1 -> PrimaryOnboardingButton(
                    text = "Продолжить",
                    onClick = { go(2) },
                    modifier = Modifier.width(200.dp),
                )
                else -> PrimaryOnboardingButton(
                    text = "Открыть Орбиту",
                    onClick = onDone,
                    modifier = Modifier.width(220.dp),
                )
            }
        }
    }

    if (showPrivacy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacy = false })
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppLogo(size = 104.dp)
        Spacer(Modifier.height(Spacing.m))
        Text(
            "Привет, это Орбита",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )
        Text(
            "Быстрый, локальный и приватный клиент электронного дневника.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        listOf(
            "Без рекламы и трекеров",
            "Работает офлайн: оценки, расписание и домашка всегда под рукой",
            "Демо-режим для просмотра без аккаунта",
            "Тёмная тема, своя иконка и виджеты",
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
private fun AuthStep(
    accountsCount: Int,
    consent: Boolean,
    onConsent: (Boolean) -> Unit,
    onShowPrivacy: () -> Unit,
    onEsia: () -> Unit,
    token: String,
    onToken: (String) -> Unit,
    showToken: Boolean,
    onToggleToken: () -> Unit,
    loading: Boolean,
    error: String?,
    onTokenLogin: () -> Unit,
    onDemo: () -> Unit,
) {
    Text(
        "Вход в дневник",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
    )
    Text(
        "Войдите через Госуслуги — это главный способ. Токен и демо-режим доступны ниже.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (accountsCount > 0) {
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            container = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.width(Spacing.s))
                Text(
                    "Вход выполнен — можно продолжить",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = consent, onCheckedChange = onConsent)
        Text(
            "Я принимаю Политику конфиденциальности и даю согласие на обработку данных",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .weight(1f)
                .clickable { onConsent(!consent) },
        )
        TextButton(onClick = onShowPrivacy) { Text("Открыть") }
    }

    // Главная акцентная кнопка шага входа.
    Button(
        onClick = onEsia,
        enabled = consent,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Icon(Icons.Rounded.AccountCircle, contentDescription = null)
        Spacer(Modifier.width(Spacing.s))
        Text("Войти через Госуслуги", fontWeight = FontWeight.Bold)
    }

    if (error != null) {
        Text(
            error,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        TextButton(onClick = onToggleToken) {
            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (showToken) "Скрыть вход по токену" else "Войти по токену")
        }
    }

    if (showToken) {
        OutlinedTextField(
            value = token,
            onValueChange = onToken,
            label = { Text("Токен или sid") },
            singleLine = false,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        PillButton(
            onClick = onTokenLogin,
            enabled = token.isNotBlank() && !loading && consent,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(Spacing.s))
            Text("Войти по токену")
        }
    }

    AppCard(
        modifier = Modifier.fillMaxWidth(),
        container = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            "Демо-режим",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
            "Реалистичные оценки, расписание и домашка без аккаунта. Реальные данные не затрагиваются.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
        )
        Spacer(Modifier.height(Spacing.s))
        PillButton(
            onClick = onDemo,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Попробовать демо-режим")
        }
    }
}

@Composable
private fun FinishStep(accountsCount: Int) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppLogo(size = 104.dp)
        Spacer(Modifier.height(Spacing.m))
        Text(
            "Всё готово",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )
        Text(
            if (accountsCount > 0) {
                "Профилей на устройстве: $accountsCount. Остальные настройки — в разделе «Ещё»."
            } else {
                "Остальные настройки — в разделе «Ещё». Войти в дневник можно на следующем экране."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        container = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        listOf(
            "Оформление: тема, акцент и иконка приложения",
            "Оценки: форма, выделение новых и порядок четвертей",
            "Табель: генератор картинки для сторис и постов",
            "Приватность: PIN-код, биометрия и скрытие оценок",
        ).forEach { line ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(Spacing.s))
                Text(
                    line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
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
