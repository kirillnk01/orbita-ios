package ru.csho.diary.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** Кроссплатформенная замена android.content.Context для UI-кода. */
class PlatformContext

val LocalPlatformContext = staticCompositionLocalOf { PlatformContext() }
