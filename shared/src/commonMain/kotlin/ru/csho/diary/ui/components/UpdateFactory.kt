package ru.csho.diary.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import ru.csho.diary.data.repo.AppUpdater
import ru.csho.diary.data.repo.NoopAppUpdater

@Composable
fun rememberAppUpdater(): AppUpdater = remember { NoopAppUpdater() }
