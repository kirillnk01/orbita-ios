package ru.orbita.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController = ComposeUIViewController { ru.orbita.shared.ui.OrbitaApp() }

fun registerBackgroundRefresh() {
    ru.orbita.shared.platform.BackgroundRefreshService().register()
}
