package ru.orbita.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController = ComposeUIViewController { ru.csho.diary.OrbitaApp() }

fun registerBackgroundRefresh() {
    ru.orbita.shared.platform.BackgroundRefreshService().register()
}
