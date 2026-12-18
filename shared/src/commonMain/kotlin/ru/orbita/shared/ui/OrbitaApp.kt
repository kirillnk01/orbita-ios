@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package ru.orbita.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import ru.orbita.shared.core.AppConfig
import ru.orbita.shared.core.DemoConfig
import ru.orbita.shared.domain.GradeCalculator
import ru.orbita.shared.domain.PinnedLessons
import ru.orbita.shared.domain.model.Account
import ru.orbita.shared.domain.model.AppSettings
import ru.orbita.shared.domain.model.Grade
import ru.orbita.shared.domain.model.Lesson
import ru.orbita.shared.platform.PlatformEsiaWebView
import ru.orbita.shared.platform.openExternalUrl
import ru.orbita.shared.ui.theme.CshoTheme
import ru.orbita.shared.ui.theme.LocalCorner
import ru.orbita.shared.ui.theme.LocalGradeShape
import ru.orbita.shared.ui.theme.LocalNewGradeBorders
import ru.orbita.shared.ui.theme.Palettes

@Composable
fun OrbitaApp() {
    val vm = remember { OrbitaViewModel() }
    val settings by vm.settings.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val account by vm.activeAccount.collectAsState()
    val message by vm.message.collectAsState()
    val showEsia by vm.showEsia.collectAsState()
    val privacyAccepted by vm.privacyAccepted.collectAsState()
    val locked by vm.locked.collectAsState()

    LaunchedEffect(message) {
        if (message != null) {
            delay(3200)
            vm.consumeMessage()
        }
    }

    CshoTheme(settings = settings) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            WallpaperBackground(settings)
            when {
                !settings.onboardingDone -> OnboardingScreen(vm = vm, settings = settings, onDone = vm::completeOnboarding)
                account == null -> LoginScreen(vm = vm, accepted = privacyAccepted)
                locked -> LockScreen(vm)
                showEsia -> EsiaAuthScreen(vm)
                else -> MainShell(vm = vm, account = account!!, accounts = accounts, settings = settings)
            }
            message?.let { text ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 84.dp),
                ) {
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingScreen(vm: OrbitaViewModel, settings: AppSettings, onDone: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    val pages = listOf(
        Triple("Орбита", "Электронный дневник ЦШО в удобном формате: оценки, расписание, домашние задания и итоговый табель.", Icons.Rounded.School),
        Triple("Material You 3", "Гибкие темы, палитры, обои, формы оценок и аккуратные карточки в стиле Material 3 Expressive.", Icons.Rounded.Palette),
        Triple("Масштаб интерфейса", "Выберите размер элементов: крупный, обычный или мелкий. Настройку можно изменить позже в разделе «Оформление».", Icons.Rounded.Settings),
        Triple("Безопасность", "Вход через Госуслуги, PIN-код, биометрия Face ID / Touch ID и локальное хранение данных на устройстве.", Icons.Rounded.Lock),
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Spacer(Modifier.height(24.dp))
            val (title, text, icon) = pages[page]
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(42.dp))
            }
            Text(title, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold)
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (page == 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Мелкий", 1 to "Обычный", 2 to "Крупный").forEach { (scale, label) ->
                        FilterChip(
                            selected = settings.uiScale == scale,
                            onClick = { vm.update { setUiScale(scale) } },
                            label = { Text(label) },
                        )
                    }
                }
                Text(
                    "Пример размера текста и элементов. Настройку можно изменить позже в разделе «Оформление».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (page == 1) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Обводка новых оценок",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.newGradeChipBorderEnabled,
                            onCheckedChange = { value -> vm.update { setNewGradeChipBorderEnabled(value) } },
                        )
                    }
                    if (settings.newGradeChipBorderEnabled) {
                        Text(
                            "Толщина: ${(settings.newGradeChipBorderWidthDp * 10f).roundToInt() / 10f} dp",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Slider(
                            value = settings.newGradeChipBorderWidthDp,
                            onValueChange = { raw ->
                                val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(1f, 4f)
                                vm.update { setNewGradeChipBorderWidth(snapped) }
                            },
                            valueRange = 1f..4f,
                            steps = 5,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Обводка карточек предметов",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.newGradeCardBorderEnabled,
                            onCheckedChange = { value -> vm.update { setNewGradeCardBorderEnabled(value) } },
                        )
                    }
                    if (settings.newGradeCardBorderEnabled) {
                        Text(
                            "Толщина: ${(settings.newGradeCardBorderWidthDp * 10f).roundToInt() / 10f} dp",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Slider(
                            value = settings.newGradeCardBorderWidthDp,
                            onValueChange = { raw ->
                                val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(1f, 4f)
                                vm.update { setNewGradeCardBorderWidth(snapped) }
                            },
                            valueRange = 1f..4f,
                            steps = 5,
                        )
                    }
                    val borders = LocalNewGradeBorders.current
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val shape = LocalGradeShape.current
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(shape)
                                .background(Color(0xFF35D07F))
                                .then(
                                    if (borders.chipEnabled) {
                                        Modifier.border(borders.chipWidth, Color(0xFFE53935), shape)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("5", color = Color(0xFF04240F), fontWeight = FontWeight.Bold)
                        }
                        val cardShape = RoundedCornerShape(LocalCorner.current)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(cardShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .then(
                                    if (borders.cardEnabled) {
                                        Modifier.border(borders.cardWidth, MaterialTheme.colorScheme.error, cardShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(12.dp),
                        ) {
                            Text("Предмет", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pages.indices.forEach { index ->
                    Box(
                        modifier = Modifier
                            .size(if (index == page) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == page) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                    )
                }
            }
            Button(onClick = {
                if (page < pages.lastIndex) page++ else onDone()
            }) {
                Text(if (page < pages.lastIndex) "Далее" else "Начать")
            }
        }
    }
}

@Composable
private fun LoginScreen(vm: OrbitaViewModel, accepted: Boolean) {
    val data by vm.data.collectAsState()
    var token by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Орбита", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black)
        Text(
            "Электронный дневник ЦШО. Войдите через Госуслуги, по токену или посмотрите демо-режим.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = accepted,
                onCheckedChange = { vm.setPrivacyAccepted(it) },
            )
            TextButton(onClick = { openExternalUrl(AppConfig.PRIVACY_URL) }) {
                Text("Согласен с Политикой конфиденциальности")
            }
        }
        Button(
            onClick = { vm.openEsia() },
            enabled = accepted,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Войти через Госуслуги")
        }
        HorizontalDivider()
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            label = { Text("Токен, guid или sid") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = accepted,
        )
        Button(
            onClick = { vm.loginWithToken(token.trim()) },
            enabled = accepted && token.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Войти по токену")
        }
        TextButton(
            onClick = {
                if (!accepted) vm.showMessage("Сначала примите Политику конфиденциальности")
                else vm.startDemo()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Попробовать демо-режим")
        }
        data.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        if (data.loading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text("Загрузка…")
            }
        }
    }
}

@Composable
private fun EsiaAuthScreen(vm: OrbitaViewModel) {
    var error by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { vm.closeEsia() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
            }
            Text("Вход через Госуслуги", style = MaterialTheme.typography.titleMedium)
        }
        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            PlatformEsiaWebView(
                startUrl = AppConfig.ESIA_START_URL,
                fallbackUrl = AppConfig.ESIA_FALLBACK_URL,
                onSid = { sid -> vm.loginWithSid(sid) },
                onError = { message -> error = message },
                onClose = { vm.closeEsia() },
            )
        }
    }
}

@Composable
private fun LockScreen(vm: OrbitaViewModel) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text("Введите PIN-код", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter(Char::isDigit).take(4) },
            label = { Text("PIN") },
            singleLine = true,
            modifier = Modifier.width(200.dp),
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (vm.checkPin(pin)) vm.unlock() else error = "Неверный PIN-код"
            },
            enabled = pin.length == 4,
        ) { Text("Войти") }
        TextButton(onClick = { vm.authenticateBiometric() }) {
            Icon(Icons.Rounded.Fingerprint, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Face ID / Touch ID")
        }
    }
}

private data class TabItem(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
private fun MainShell(vm: OrbitaViewModel, account: Account, accounts: List<Account>, settings: AppSettings) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    val tabs = listOf(
        TabItem("home", "Главная", Icons.Rounded.Home),
        TabItem("schedule", "Дневник", Icons.Rounded.CalendarMonth),
        TabItem("grades", "Оценки", Icons.Rounded.Grade),
        TabItem("tools", "Инструменты", Icons.Rounded.Build),
        TabItem("more", "Ещё", Icons.Rounded.MoreHoriz),
    )
    val showTabs = tabs.any { it.route == route }
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (showTabs) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = nav, startDestination = "home") {
                composable("home") {
                    HomeTab(
                        vm = vm,
                        account = account,
                        settings = settings,
                        navigate = { route -> nav.navigate(route) { launchSingleTop = true } },
                    )
                }
                composable("grades") {
                    GradesTab(vm = vm, settings = settings, navigate = { route -> nav.navigate(route) })
                }
                composable("schedule") { ScheduleTab(vm) }
                composable("tools") {
                    ToolsTab(vm = vm, navigate = { route -> nav.navigate(route) })
                }
                composable("notes") { NotesTab(vm = vm, onBack = { nav.popBackStack() }) }
                composable("search") {
                    SearchTab(vm = vm, settings = settings, onBack = { nav.popBackStack() })
                }
                composable("more") {
                    MoreScreen(
                        vm = vm,
                        account = account,
                        accounts = accounts,
                        settings = settings,
                        onOpen = { nav.navigate(it) },
                    )
                }
                composable("settings") { SettingsScreen(vm, settings, onBack = { nav.popBackStack() }) }
                composable("notifications") { NotificationsScreen(vm, settings, onBack = { nav.popBackStack() }) }
                composable("backups") { BackupsScreen(vm, onBack = { nav.popBackStack() }) }
                composable("security") { SecurityScreen(vm, settings, onBack = { nav.popBackStack() }) }
                composable("privacy") { PrivacyScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}

@Composable
private fun HomeScreen(vm: OrbitaViewModel, account: Account, onOpenGrades: () -> Unit) {
    val data by vm.data.collectAsState()
    val subjects = remember(data.subjects) { vm.orderedSubjects() }
    val allGrades = subjects.flatMap { it.grades }
    val average = GradeCalculator.average(allGrades)
    val newCount = allGrades.count { it.isNew }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Орбита", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
        Text(
            "Здравствуйте, ${account.shortName}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Средний балл", style = MaterialTheme.typography.labelLarge)
                Text(
                    GradeCalculator.format(average),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    "Прогноз: ${GradeCalculator.predicted(average)} · ${data.periodLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (newCount > 0) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenGrades),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Новые оценки: $newCount", fontWeight = FontWeight.Bold)
                        Text("Откройте экран «Оценки», чтобы посмотреть", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Text("Сегодня", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        val today = data.lessons.take(4)
        if (today.isEmpty()) {
            Text("Уроков нет или данные ещё не загружены", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            today.forEach { lesson -> LessonRow(lesson) }
        }
        if (data.loading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Обновление…")
            }
        }
        data.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (account.guid == DemoConfig.GUID) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Text("Демо-режим", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun LessonRow(lesson: Lesson) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
                Text(lesson.timeBegin.ifBlank { lesson.number.toString() }, fontWeight = FontWeight.Bold)
                Text(lesson.timeEnd, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(lesson.subject, style = MaterialTheme.typography.titleMedium)
                if (lesson.cabinet.isNotBlank()) {
                    Text("Каб. ${lesson.cabinet}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (lesson.homework.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("ДЗ: ${lesson.homework}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun GradesScreen(vm: OrbitaViewModel, settings: AppSettings) {
    val data by vm.data.collectAsState()
    val subjects = remember(data.subjects, settings.subjectSort, settings.pinnedLessons) {
        vm.orderedSubjects(settings.subjectSort, settings.pinnedLessons)
    }
    var selectedSubject by remember { mutableStateOf<SubjectWithGrades?>(null) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val sortOptions = listOf(1 to "По названию", 0 to "По новым")
    val hasNew = subjects.any { it.hasNewGrades }
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Оценки",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            Box {
                IconButton(onClick = { sortMenuOpen = true }) {
                    Icon(Icons.Rounded.Sort, contentDescription = "Сортировка")
                }
                DropdownMenu(
                    expanded = sortMenuOpen,
                    onDismissRequest = { sortMenuOpen = false },
                ) {
                    sortOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.second) },
                            leadingIcon = if (settings.subjectSort == option.first) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else {
                                null
                            },
                            onClick = {
                                vm.update { setSubjectSort(option.first) }
                                sortMenuOpen = false
                            },
                        )
                    }
                }
            }
            if (hasNew) {
                TextButton(onClick = { vm.markAllSeen() }) {
                    Text("Отметить всё прочитанным")
                }
            }
        }
        if (subjects.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (data.loading) CircularProgressIndicator() else Text("Оценок пока нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(subjects, key = { it.subject.subjectGuid }) { item ->
                    SubjectCard(
                        item = item,
                        pinned = PinnedLessons.isPinned(
                            settings.pinnedLessons,
                            "g:" + item.subject.subjectGuid,
                        ),
                        onTogglePin = { vm.toggleSubjectPin(item.subject.subjectGuid) },
                        onClick = {
                            vm.markSubjectSeen(item.subject.subjectGuid)
                            selectedSubject = item
                        },
                    )
                }
            }
        }
    }
    selectedSubject?.let { item ->
        val latest = remember(data.subjects, item.subject.subjectGuid) {
            subjects.firstOrNull { it.subject.subjectGuid == item.subject.subjectGuid } ?: item
        }
        AlertDialog(
            onDismissRequest = { selectedSubject = null },
            title = { Text(latest.subject.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    latest.grades.forEach { grade ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            GradePill(grade)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(grade.typeName.ifBlank { "Оценка" })
                                Text(
                                    listOfNotNull(
                                        grade.date,
                                        if (grade.weight != 1.0) "вес ${GradeCalculator.format(grade.weight)}" else null,
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        "Средний: ${GradeCalculator.format(GradeCalculator.average(latest.grades))} · прогноз ${GradeCalculator.predicted(GradeCalculator.average(latest.grades))}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedSubject = null }) { Text("Закрыть") }
            },
        )
    }
}

@Composable
private fun SubjectCard(
    item: SubjectWithGrades,
    onClick: () -> Unit,
    pinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(LocalCorner.current)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .then(
                if (item.hasNewGrades && LocalNewGradeBorders.current.cardEnabled) {
                    Modifier.border(LocalNewGradeBorders.current.cardWidth, scheme.error, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(scheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.School, contentDescription = null, tint = scheme.onSecondaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.subject.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    item.subject.teacher.ifBlank { " " },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                if (item.newGradesCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    Surface(color = scheme.primary, contentColor = scheme.onPrimary, shape = CircleShape) {
                        Text(
                            "Новые: ${item.newGradesCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    GradeCalculator.format(GradeCalculator.average(item.grades)),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                )
                Text("средний", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
            if (onTogglePin != null) {
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onTogglePin) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = if (pinned) "Открепить предмет" else "Закрепить предмет",
                        tint = if (pinned) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
            }
        }
        val displayed = remember(item.grades) { item.grades.sortedByDescending { it.isNew } }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(displayed) { _, grade ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GradePill(grade)
                    Text(grade.date.take(5), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun gradeColors(value: Int): Pair<Color, Color> = when (value) {
    5 -> Color(0xFF35D07F) to Color(0xFF04240F)
    4 -> Color(0xFFFFC53D) to Color(0xFF2A1B00)
    3 -> Color(0xFFFF9A4D) to Color(0xFF2C1500)
    2, 1 -> Color(0xFFFF6259) to Color(0xFF2A0200)
    else -> Color(0xFFB0A7B8) to Color(0xFF22103C)
}

@Composable
private fun GradePill(grade: Grade) {
    val (bg, fg) = gradeColors(grade.value)
    val shape = LocalGradeShape.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(bg)
            .then(
                if (grade.isNew && LocalNewGradeBorders.current.chipEnabled) {
                    Modifier.border(LocalNewGradeBorders.current.chipWidth, Color(0xFFE53935), shape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(grade.value.toString(), color = fg, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
private fun ScheduleScreen(vm: OrbitaViewModel) {
    val data by vm.data.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Расписание", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.loginWithToken("") }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
            }
        }
        if (data.lessons.isEmpty()) {
            Text("На сегодня уроков нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(data.lessons, key = { it.id }) { lesson -> LessonRow(lesson) }
            }
        }
    }
}

@Composable
private fun MoreScreen(
    vm: OrbitaViewModel,
    account: Account,
    accounts: List<Account>,
    settings: AppSettings,
    onOpen: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ещё", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(account.initials, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(account.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        listOf(account.grade, account.school).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        if (accounts.size > 1) {
            Text("Профили", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            accounts.forEach { profile ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (profile.guid == account.guid) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().clickable { vm.switchAccount(profile.guid) },
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, fontWeight = if (profile.guid == account.guid) FontWeight.Bold else FontWeight.Normal)
                            Text(profile.grade, style = MaterialTheme.typography.labelSmall)
                        }
                        if (profile.guid == account.guid) {
                            Icon(Icons.Rounded.Check, contentDescription = "Активный")
                        } else {
                            IconButton(onClick = { vm.deleteAccount(profile.guid) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить профиль")
                            }
                        }
                    }
                }
            }
        }
        MenuRow(Icons.Rounded.Palette, "Оформление и темы", "Палитры Material You 3, обои, формы") { onOpen("settings") }
        MenuRow(Icons.Rounded.Notifications, "Уведомления", "Фоновая проверка оценок и тестовый пуш") { onOpen("notifications") }
        MenuRow(Icons.Rounded.Settings, "Резервные копии и табель", "PNG-табель, экспорт и импорт JSON") { onOpen("backups") }
        MenuRow(Icons.Rounded.Lock, "Безопасность", "PIN-код и Face ID / Touch ID") { onOpen("security") }
        MenuRow(Icons.Rounded.School, "Политика конфиденциальности", "Как хранятся и защищаются данные") { onOpen("privacy") }
        Button(
            onClick = { vm.logout() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Icon(Icons.Rounded.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Выйти из профиля")
        }
    }
}

@Composable
private fun MenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SettingsScreen(vm: OrbitaViewModel, settings: AppSettings, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        TopAppBar(
            title = { Text("Оформление") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
            },
        )
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Палитра Material You 3", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Palettes.all) { palette ->
                    val seed = palette.swatch.toArgb()
                    FilterChip(
                        selected = settings.accentSeed == seed,
                        onClick = { vm.update { setAccent(seed) } },
                        label = { Text(palette.name) },
                        leadingIcon = {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(palette.swatch))
                        },
                    )
                }
            }
            Text("Тема", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Системная", 1 to "Тёмная", 2 to "Светлая").forEach { (mode, label) ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { vm.update { setThemeMode(mode) } },
                        label = { Text(label) },
                    )
                }
            }
            Text("Скругления карточек", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "16 dp", 1 to "28 dp", 2 to "40 dp").forEach { (style, label) ->
                    FilterChip(
                        selected = settings.cornerStyle == style,
                        onClick = { vm.update { setCornerStyle(style) } },
                        label = { Text(label) },
                    )
                }
            }
            Text("Форма плашек оценок", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Круг", 1 to "Квадрат", 2 to "Печенька").forEach { (style, label) ->
                    FilterChip(
                        selected = settings.gradeShape == style,
                        onClick = { vm.update { setGradeShape(style) } },
                        label = { Text(label) },
                    )
                }
            }
            Text("Сортировка предметов", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(1 to "По названию", 0 to "Новые оценки")) { option ->
                    FilterChip(
                        selected = settings.subjectSort == option.first,
                        onClick = { vm.update { setSubjectSort(option.first) } },
                        label = { Text(option.second) },
                    )
                }
            }
            Text(
                "Закреплённые предметы всегда остаются в начале списка.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Выделение новых оценок", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Обводка новых оценок",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = settings.newGradeChipBorderEnabled,
                    onCheckedChange = { value -> vm.update { setNewGradeChipBorderEnabled(value) } },
                )
            }
            if (settings.newGradeChipBorderEnabled) {
                Text(
                    "Толщина: ${(settings.newGradeChipBorderWidthDp * 10f).roundToInt() / 10f} dp",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = settings.newGradeChipBorderWidthDp,
                    onValueChange = { raw ->
                        val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(1f, 4f)
                        vm.update { setNewGradeChipBorderWidth(snapped) }
                    },
                    valueRange = 1f..4f,
                    steps = 5,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Обводка карточек предметов",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = settings.newGradeCardBorderEnabled,
                    onCheckedChange = { value -> vm.update { setNewGradeCardBorderEnabled(value) } },
                )
            }
            if (settings.newGradeCardBorderEnabled) {
                Text(
                    "Толщина: ${(settings.newGradeCardBorderWidthDp * 10f).roundToInt() / 10f} dp",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = settings.newGradeCardBorderWidthDp,
                    onValueChange = { raw ->
                        val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(1f, 4f)
                        vm.update { setNewGradeCardBorderWidth(snapped) }
                    },
                    valueRange = 1f..4f,
                    steps = 5,
                )
            }
            val borders = LocalNewGradeBorders.current
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val shape = LocalGradeShape.current
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(shape)
                        .background(Color(0xFF35D07F))
                        .then(
                            if (borders.chipEnabled) {
                                Modifier.border(borders.chipWidth, Color(0xFFE53935), shape)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("5", color = Color(0xFF04240F), fontWeight = FontWeight.Bold)
                }
                val previewShape = RoundedCornerShape(LocalCorner.current)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(previewShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .then(
                            if (borders.cardEnabled) {
                                Modifier.border(borders.cardWidth, MaterialTheme.colorScheme.error, previewShape)
                            } else {
                                Modifier
                            },
                        )
                        .padding(12.dp),
                ) {
                    Text("Предмет", style = MaterialTheme.typography.titleSmall)
                }
            }
            Text("Обои", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(onClick = { vm.pickWallpaper() }) {
                Text("Выбрать фото из галереи")
            }
            if (settings.wallpaperUri.isNotBlank()) {
                Text("Выбраны: ${settings.wallpaperUri}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Размытие: ${settings.wallpaperBlur}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Slider(
                    value = settings.wallpaperBlur.toFloat(),
                    onValueChange = { raw ->
                        vm.update {
                            setWallpaper(settings.wallpaperUri, raw.roundToInt().coerceIn(0, 40), settings.wallpaperDim)
                        }
                    },
                    valueRange = 0f..40f,
                )
                Text(
                    "Затемнение: ${settings.wallpaperDim}%",
                    style = MaterialTheme.typography.bodySmall,
                )
                Slider(
                    value = settings.wallpaperDim.toFloat(),
                    onValueChange = { raw ->
                        vm.update {
                            setWallpaper(settings.wallpaperUri, settings.wallpaperBlur, raw.roundToInt().coerceIn(0, 85))
                        }
                    },
                    valueRange = 0f..85f,
                )
            }
            Text("Шрифт", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Обычный", 1 to "Круглый", 2 to "Строгий").forEach { (font, label) ->
                    FilterChip(
                        selected = settings.fontStyle == font,
                        onClick = { vm.update { setFont(font) } },
                        label = { Text(label) },
                    )
                }
            }
            Text("Масштаб", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Мелкий", 1 to "Обычный", 2 to "Крупный").forEach { (scale, label) ->
                    FilterChip(
                        selected = settings.uiScale == scale,
                        onClick = { vm.update { setUiScale(scale) } },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationsScreen(vm: OrbitaViewModel, settings: AppSettings, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        TopAppBar(
            title = { Text("Уведомления") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
            },
        )
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Уведомления об оценках", style = MaterialTheme.typography.titleMedium)
                    Text("Новые, исправленные и убранные оценки", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { value -> vm.update { setNotificationsEnabled(value) } },
                )
            }
            Text("Время показа оценок", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(7, 8, 9, 10, 12, 14, 16, 18, 20)) { hour ->
                    FilterChip(
                        selected = settings.gradeNotifyHour == hour,
                        onClick = { vm.update { setGradeNotifyTime(hour, 0) } },
                        label = { Text("${hour.toString().padStart(2, '0')}:00") },
                    )
                }
            }
            Button(onClick = { vm.testNotification() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Notifications, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Отправить тестовое уведомление")
            }
            Button(onClick = { vm.background.schedule() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Запланировать фоновую проверку")
            }
            Text(
                "Разрешение на уведомления: ${if (vm.notifications.canPost()) "разрешено" else "ограничено системой"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BackupsScreen(vm: OrbitaViewModel, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()),
    ) {
        TopAppBar(
            title = { Text("Табель и резервные копии") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
            },
        )
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { vm.exportReportCardPng() }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Text("Сохранить итоговый табель (PNG)")
            }
            Button(onClick = { vm.exportBackupJson() }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Text("Экспортировать JSON-бэкап")
            }
            Button(onClick = { vm.pickBackup() }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Text("Выбрать JSON-бэкап")
            }
            Text(
                "Файлы сохраняются через системный лист «Поделиться» или выбор файла в iOS.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SecurityScreen(vm: OrbitaViewModel, settings: AppSettings, onBack: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()),
    ) {
        TopAppBar(
            title = { Text("Безопасность") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
            },
        )
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                "PIN-код хранится только в виде хеша в защищённом хранилище (Keychain на iOS).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                label = { Text("Новый PIN из 4 цифр") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { vm.setPin(pin); pin = "" }, enabled = pin.length == 4) {
                    Text("Сохранить PIN")
                }
                TextButton(onClick = { vm.clearPin() }) { Text("Удалить PIN") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Face ID / Touch ID", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (settings.biometric) "Включено" else "Выключено",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.biometric,
                    onCheckedChange = { value -> vm.update { setBiometric(value) } },
                )
            }
            Button(onClick = { vm.authenticateBiometric() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Проверить Face ID / Touch ID")
            }
        }
    }
}

@Composable
private fun PrivacyScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        TopAppBar(
            title = { Text("Политика конфиденциальности") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val sections = listOf(
                "1. Назначение" to "«Орбита» — неофициальный клиент электронного дневника ЦШО (edu.orb.ru). Приложение помогает смотреть оценки, расписание и домашние задания.",
                "2. Какие данные используются" to "Только данные вашего аккаунта дневника: идентификатор guid, ключ доступа apikey, sid и sessionId, а также оценки, расписание и настройки. Пароль Госуслуг приложению не передаётся.",
                "3. Вход через Госуслуги" to "Авторизация проходит на официальных страницах edu.orb.ru и Госуслуг во встроенном WKWebView. Приложение читает только результат входа (sid) и cookie X1_SSO.",
                "4. Где хранятся данные" to "Данные хранятся локально: Room KMP и DataStore KMP. На iOS идентификаторы guid, apikey, sid, sessionId сохраняются в Keychain (Security.framework). PIN хранится только как хеш.",
                "5. Передача третьим лицам" to "Приложение общается только с edu.orb.ru, mp.edu.orb.ru и порталом Госуслуг. Данные не передаются рекламным сетям и аналитике.",
                "6. Удаление данных" to "Профиль и все локальные данные удаляются в разделе «Ещё» или при удалении приложения. Резервные копии вы сохраняете и удаляете сами.",
                "7. Права пользователя" to "Вы можете запросить информацию об обработке данных, исправить или удалить их. Поддержка: ${AppConfig.SUPPORT_URL}.",
            )
            sections.forEach { (title, body) ->
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Button(onClick = { openExternalUrl(AppConfig.PRIVACY_URL) }, modifier = Modifier.fillMaxWidth()) {
                Text("Открыть веб-версию политики")
            }
        }
    }
}
