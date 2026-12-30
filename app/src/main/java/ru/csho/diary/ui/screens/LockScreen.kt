package ru.csho.diary.ui.screens

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.csho.diary.domain.Greeting
import ru.csho.diary.ui.AppViewModel
import ru.csho.diary.ui.UnlockResult
import ru.csho.diary.ui.theme.LocalGradeShape
import ru.csho.diary.ui.theme.Spacing
import ru.csho.diary.ui.theme.appLogoResource

private val DIGIT_LETTERS = mapOf(
    "2" to "ABC",
    "3" to "DEF",
    "4" to "GHI",
    "5" to "JKL",
    "6" to "MNO",
    "7" to "PQRS",
    "8" to "TUV",
    "9" to "WXYZ",
)

@Composable
fun LockScreen(vm: AppViewModel, onUnlocked: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val account by vm.activeAccount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var errorIndicators by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var resetDialog by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val screenScale = remember { Animatable(1f) }
    val screenAlpha = remember { Animatable(1f) }
    val screenOffset = remember { Animatable(0f) }
    // Одна общая форма для индикаторов и кнопок PIN.
    val pinShape = LocalGradeShape.current

    fun vibrateError() {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (vibrator.hasVibrator()) {
            runCatching {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            }
        }
    }

    suspend fun playShake() {
        shake.snapTo(0f)
        shake.animateTo(28f, tween(50))
        shake.animateTo(-24f, tween(60))
        shake.animateTo(18f, tween(55))
        shake.animateTo(-12f, tween(50))
        shake.animateTo(6f, tween(45))
        shake.animateTo(0f, tween(45))
    }

    fun submit(value: String) {
        if (checking || success) return
        checking = true
        scope.launch {
            val result = vm.verifyPin(value)
            when (result) {
                UnlockResult.MAIN, UnlockResult.DECOY -> {
                    checking = false
                    success = true
                    // Индикаторы подпрыгивают волной (задержка 40 мс на каждый).
                    delay(40L * 3 + 260L)
                    // Весь экран увеличивается, уходит вверх и растворяется.
                    coroutineScope {
                        launch { screenScale.animateTo(1.08f, tween(340)) }
                        launch { screenAlpha.animateTo(0f, tween(320)) }
                        launch { screenOffset.animateTo(-40f, tween(340)) }
                    }
                    vm.completeUnlock(result)
                    onUnlocked()
                }
                UnlockResult.WRONG -> {
                    checking = false
                    error = "Неверный PIN"
                    errorIndicators = true
                    vibrateError()
                    playShake()
                    pin = ""
                    errorIndicators = false
                }
            }
        }
    }

    fun biometric() {
        // Защита от вызова, когда биометрия выключена.
        if (!settings.biometric) return
        val activity = context as? FragmentActivity ?: return
        runCatching {
            val prompt = BiometricPrompt(
                activity,
                androidx.core.content.ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        vm.unlockBiometric()
                        onUnlocked()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        error = errString.toString()
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Вход в Орбиту")
                .setSubtitle("Подтвердите личность")
                .setNegativeButtonText("Использовать PIN")
                .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build()
            prompt.authenticate(info)
        }.onFailure { error = "Биометрия недоступна" }
    }

    fun appendDigit(digit: String) {
        if (checking || success) return
        if (pin.length < 4) {
            error = null
            errorIndicators = false
            pin += digit
            if (pin.length == 4) submit(pin)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = screenScale.value
                scaleY = screenScale.value
                alpha = screenAlpha.value
                translationY = screenOffset.value.dp.toPx()
            }
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Иконка приложения под выбранный вариант (светлая/тёмная).
            Image(
                painter = painterResource(appLogoResource()),
                contentDescription = "Иконка приложения Орбита",
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(32.dp)),
            )
            Spacer(Modifier.height(Spacing.l))
            Text(
                Greeting.firstName(account?.name.orEmpty()).ifBlank { "Орбита" },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Введите PIN-код",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.xl))
            Row(
                modifier = Modifier.offset(x = shake.value.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { index ->
                    PinDot(
                        index = index,
                        filled = pin.length > index,
                        error = errorIndicators,
                        success = success,
                        shape = pinShape,
                        digit = pin.getOrNull(index)?.toString().orEmpty(),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s))
            Text(
                error ?: " ",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(Spacing.m))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        row.forEach { digit ->
                            KeypadButton(
                                label = digit,
                                shape = pinShape,
                                subtitle = DIGIT_LETTERS[digit].orEmpty(),
                                enabled = !checking && !success,
                                onClick = { appendDigit(digit) },
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (settings.biometric) {
                        KeypadButton(
                            label = "bio",
                            shape = pinShape,
                            enabled = !checking && !success,
                            onClick = { biometric() },
                        )
                    } else {
                        Spacer(Modifier.size(76.dp))
                    }
                    KeypadButton(
                        label = "0",
                        shape = pinShape,
                        enabled = !checking && !success,
                        onClick = { appendDigit("0") },
                    )
                    KeypadButton(
                        label = "del",
                        shape = pinShape,
                        enabled = !checking && !success,
                        onClick = { if (pin.isNotEmpty() && !checking && !success) pin = pin.dropLast(1) },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = { resetDialog = true }, enabled = !success) {
                Text("Забыли PIN?", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (resetDialog) {
        AlertDialog(
            onDismissRequest = { resetDialog = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = { Text("Сброс PIN-кода") },
            text = {
                Text(
                    "PIN хранится только на устройстве и не может быть восстановлен. " +
                        "Сброс удалит защиту и профили входа; кэш дневника останется. " +
                        "После сброса потребуется войти заново.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    resetDialog = false
                    vm.resetProtection()
                    onUnlocked()
                }) { Text("Сбросить и выйти") }
            },
            dismissButton = {
                TextButton(onClick = { resetDialog = false }) { Text("Отмена") }
            },
        )
    }
}

/**
 * Индикатор одной цифры PIN: пустой тусклый кружок, при вводе цифры
 * пружиной раскрывается в фигуру Material 3, внутри фигуры — введённая цифра.
 */
@Composable
private fun PinDot(
    index: Int,
    filled: Boolean,
    error: Boolean,
    success: Boolean,
    shape: Shape,
    digit: String,
) {
    val scheme = MaterialTheme.colorScheme
    val expand = remember { Animatable(0f) }
    val bounce = remember { Animatable(0f) }

    LaunchedEffect(filled) {
        if (filled) {
            expand.snapTo(0f)
            expand.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 400f))
        } else {
            expand.snapTo(0f)
        }
    }
    LaunchedEffect(success) {
        if (success) {
            delay(index * 40L)
            bounce.animateTo(-10f, tween(140))
            bounce.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 400f))
        } else {
            bounce.snapTo(0f)
        }
    }

    val targetColor = when {
        error -> scheme.error
        filled -> scheme.primary
        else -> scheme.surfaceVariant
    }
    val color by animateColorAsState(targetColor, tween(160), label = "pinDotColor")
    val contentColor = if (error) scheme.onError else scheme.onPrimary

    Box(
        modifier = Modifier
            .size(34.dp)
            .graphicsLayer { translationY = bounce.value.dp.toPx() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val e = expand.value
            val emptyR = 4.5.dp.toPx()
            val bigR = 14.dp.toPx()
            val radius = emptyR + (bigR - emptyR) * e
            val cx = size.width / 2f
            val cy = size.height / 2f
            if (e <= 0.001f) {
                drawCircle(color = color, radius = radius, center = Offset(cx, cy))
            } else {
                val outline = shape.createOutline(Size(radius * 2f, radius * 2f), layoutDirection, this)
                val path = (outline as? Outline.Generic)?.path
                if (path != null) {
                    path.translate(Offset(cx - radius, cy - radius))
                    drawPath(path, color)
                } else {
                    drawCircle(color = color, radius = radius, center = Offset(cx, cy))
                }
            }
        }
        if (digit.isNotEmpty()) {
            Text(
                digit,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = expand.value),
            )
        }
    }
}

/**
 * Кнопка клавиатуры Pixel: круг, при нажатии пружиной превращается в
 * скруглённый квадрат, слегка сжимается и меняет цвет на primaryContainer.
 */
@Composable
private fun KeypadButton(
    label: String,
    onClick: () -> Unit,
    shape: Shape,
    subtitle: String = "",
    enabled: Boolean = true,
    width: Dp = 76.dp,
    height: Dp = 76.dp,
    containerOverride: Color? = null,
    contentOverride: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "keyScale",
    )
    val container by animateColorAsState(
        targetValue = when {
            !enabled -> scheme.surfaceContainerHigh.copy(alpha = 0.5f)
            pressed -> scheme.primaryContainer
            containerOverride != null -> containerOverride
            else -> scheme.surfaceContainerHigh
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "keyContainer",
    )
    val content by animateColorAsState(
        targetValue = when {
            pressed -> scheme.onPrimaryContainer
            contentOverride != null -> contentOverride
            else -> scheme.onSurface
        },
        animationSpec = tween(160),
        label = "keyContent",
    )

    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (label) {
            "del" -> Icon(
                Icons.Rounded.Backspace,
                contentDescription = "Удалить",
                tint = content,
            )
            "bio" -> Icon(
                Icons.Rounded.Fingerprint,
                contentDescription = "Биометрия",
                tint = if (pressed) content else scheme.primary,
            )
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    label,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Medium,
                    color = content,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = content.copy(alpha = 0.65f),
                        letterSpacing = 1.sp,
                    )
                }
            }
        }
    }
}
