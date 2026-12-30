@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package ru.csho.diary

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ru.csho.diary.core.BatteryOptimization
import ru.csho.diary.core.DemoConfig
import ru.csho.diary.ui.AppViewModel
import ru.csho.diary.ui.AppVmFactory
import ru.csho.diary.ui.GradesViewModel
import ru.csho.diary.ui.MoreViewModel
import ru.csho.diary.ui.NotesViewModel
import ru.csho.diary.ui.ScheduleViewModel
import ru.csho.diary.ui.ToolsViewModel
import ru.csho.diary.ui.auth.LoginScreen
import ru.csho.diary.ui.components.AppBackground
import ru.csho.diary.ui.components.NavPanel
import ru.csho.diary.ui.components.NavPanelItem
import ru.csho.diary.ui.components.FeatureTutorialOverlay
import ru.csho.diary.ui.components.TutorialAnchors
import ru.csho.diary.ui.components.TutorialPage
import ru.csho.diary.ui.components.UpdatePromptDialog
import ru.csho.diary.ui.components.rememberAppUpdater
import ru.csho.diary.ui.navigation.Route
import ru.csho.diary.ui.navigation.asRoute
import ru.csho.diary.ui.screens.AnalyticsScreen
import ru.csho.diary.ui.screens.AppearanceScreen
import ru.csho.diary.ui.screens.ArchiveScreen
import ru.csho.diary.ui.screens.BackupScreen
import ru.csho.diary.ui.screens.CalculatorScreen
import ru.csho.diary.ui.screens.DataScreen
import ru.csho.diary.ui.screens.DashboardSettingsScreen
import ru.csho.diary.ui.screens.DebugScreen
import ru.csho.diary.ui.screens.DemoModeScreen
import ru.csho.diary.ui.screens.DiagnosticsScreen
import ru.csho.diary.ui.screens.GradeSettingsScreen
import ru.csho.diary.ui.screens.GradesScreen
import ru.csho.diary.ui.screens.HolidayScreen
import ru.csho.diary.ui.screens.HomeScreen
import ru.csho.diary.ui.screens.LockScreen
import ru.csho.diary.ui.screens.MoreScreen
import ru.csho.diary.ui.screens.NotesScreen
import ru.csho.diary.ui.screens.NotificationsSettingsScreen
import ru.csho.diary.ui.screens.OnboardingScreen
import ru.csho.diary.ui.screens.PrivacyPolicyScreen
import ru.csho.diary.ui.screens.ReportCardGeneratorScreen
import ru.csho.diary.ui.screens.ReportCardScreen
import ru.csho.diary.ui.screens.ResultsScreen
import ru.csho.diary.ui.screens.ScheduleScreen
import ru.csho.diary.ui.screens.SearchScreen
import ru.csho.diary.ui.screens.SecurityScreen
import ru.csho.diary.ui.screens.SettingsScreen
import ru.csho.diary.ui.screens.SubjectDetailScreen
import ru.csho.diary.ui.screens.TeachersScreen
import ru.csho.diary.ui.screens.ToolsScreen
import ru.csho.diary.ui.screens.UpdateScreen
import ru.csho.diary.ui.screens.WidgetsScreen
import ru.csho.diary.ui.theme.CshoTheme
import ru.csho.diary.platform.platformSetAppIcon

private class TabSpec(
    val route: Route,
    val label: String,
    val icon: ImageVector,
)

// Пять разделов в плавающей пилюле: без подписей, только иконки.
private val tabs = listOf(
    TabSpec(Route.Home, "Главная", Icons.Rounded.Home),
    TabSpec(Route.Schedule, "Дневник", Icons.Rounded.CalendarMonth),
    TabSpec(Route.Grades, "Оценки", Icons.Rounded.Grade),
    TabSpec(Route.More, "Ещё", Icons.Rounded.MoreHoriz),
)

@Composable
fun OrbitaApp() {
    AppGraph.init()
    val vm = remember { AppViewModel(AppGraph) }
    val factory = remember { AppVmFactory(AppGraph) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    // Иконка приложения (Светлая / Тёмная) — синхронизируем с рабочим столом iOS.
    LaunchedEffect(settings.appIconDark) {
        platformSetAppIcon(settings.appIconDark)
    }
    CshoTheme(settings = settings) {
        AppRoot(vm = vm, factory = factory)
    }
}

@Composable
private fun AppRoot(
    vm: AppViewModel,
    factory: AppVmFactory,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val account by vm.activeAccount.collectAsStateWithLifecycle()
    val decoy by vm.decoy.collectAsStateWithLifecycle()
    val ready by vm.ready.collectAsStateWithLifecycle()
    val lockChecked by vm.lockChecked.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val locked by vm.locked.collectAsStateWithLifecycle()
    val batteryAllowed = true
    val updater = rememberAppUpdater()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = backStackEntry?.destination

    LaunchedEffect(Unit) {
        vm.events.collect { message -> snackbar.showSnackbar(message) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, settings.hasPin, account?.guid) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && settings.hasPin && account != null) {
                vm.lockIfProtected()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val showBatteryDialog = false
    if (showBatteryDialog) {
        AlertDialog(
            onDismissRequest = { vm.dismissBatteryPrompt() },
            title = { Text("Фоновая работа") },
            text = { Text("Фоновые уведомления") },
            confirmButton = {
                TextButton(onClick = { vm.dismissBatteryPrompt() }) { Text("Разрешить") }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissBatteryPrompt() }) { Text("Позже") }
            },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackground(settings)
        UpdatePromptDialog(updater)

        when {
            !ready || !lockChecked -> SplashScreen()

            !settings.onboardingDone -> OnboardingScreen(
                vm = vm,
                onDone = { vm.completeOnboarding() },
            )

            settings.hasPin && locked -> LockScreen(
                vm = vm,
                onUnlocked = { vm.markUnlocked() },
            )

            accounts.isEmpty() || account == null -> LoginScreen(vm = vm)

            else -> {
                val isTab = tabs.any { tab -> current?.hasRoute(tab.route::class) == true }

                fun navigate(route: String) {
                    if (route.isBlank()) return
                    runCatching {
                        navController.navigate(route.asRoute()) { launchSingleTop = true }
                    }
                }

                fun goBack() {
                    if (!navController.popBackStack()) {
                        navController.navigate(Route.Home) { launchSingleTop = true }
                    }
                }

                fun navigateTab(route: Route) {
                    if (current?.hasRoute(route::class) == true) {
                        navController.popBackStack(route, inclusive = false)
                        return
                    }
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbar) },
                    bottomBar = {
                        if (isTab) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val selectedKey = tabs
                                    .firstOrNull { current?.hasRoute(it.route::class) == true }
                                    ?.route?.let { it::class.simpleName.orEmpty() }
                                    .orEmpty()
                                NavPanel(
                                    items = tabs.map { tab ->
                                        NavPanelItem(
                                            key = tab.route::class.simpleName.orEmpty(),
                                            label = tab.label,
                                            icon = tab.icon,
                                            testTag = "tab_" + tab.route::class.simpleName.orEmpty().lowercase(),
                                        )
                                    },
                                    selectedKey = selectedKey,
                                    showLabels = settings.navStyle != 2,
                                    onSelect = { key ->
                                        tabs.firstOrNull { it.route::class.simpleName == key }
                                            ?.let { navigateTab(it.route) }
                                    },
                                    modifier = Modifier
                                        .widthIn(max = 560.dp)
                                        .testTag("nav_panel"),
                                )
                            }
                        }
                    },
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Route.Home,
                            modifier = Modifier.fillMaxSize(),
                            enterTransition = {
                                fadeIn(tween(240)) + scaleIn(
                                    initialScale = 0.96f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            },
                            exitTransition = { fadeOut(tween(160)) },
                            popEnterTransition = { fadeIn(tween(200)) + scaleIn(initialScale = 0.98f) },
                            popExitTransition = { fadeOut(tween(140)) },
                        ) {
                            composable<Route.Home> {
                                HomeScreen(vm = vm, navigate = ::navigate, decoy = decoy)
                            }
                            composable<Route.Schedule> {
                                val screenVm: ScheduleViewModel = remember { factory.schedule() }
                                ScheduleScreen(vm = screenVm, navigate = ::navigate, decoy = decoy)
                            }
                            composable<Route.Grades> {
                                val screenVm: GradesViewModel = remember { factory.grades() }
                                GradesScreen(
                                    vm = screenVm,
                                    navigate = ::navigate,
                                    decoy = decoy,
                                    showPeriodAverages = settings.showPeriodAverages,
                                )
                            }
                            composable<Route.Tools> {
                                ToolsScreen(navigate = ::navigate)
                            }
                            composable<Route.More> {
                                val screenVm: MoreViewModel = remember { factory.more() }
                                MoreScreen(
                                    vm = vm,
                                    more = screenVm,
                                    navigate = ::navigate,
                                    decoy = decoy,
                                    onExitDecoy = { vm.exitDecoy() },
                                    onProfiles = { vm.logout() },
                                    updater = updater,
                                )
                            }
                            composable<Route.Search> {
                                val screenVm: ToolsViewModel = remember { factory.tools() }
                                SearchScreen(vm = screenVm, navigateBack = ::goBack, navigate = ::navigate)
                            }
                            composable<Route.Notes> {
                                val screenVm: NotesViewModel = remember { factory.notes() }
                                NotesScreen(vm = screenVm, navigateBack = ::goBack, decoy = decoy)
                            }
                            composable<Route.Note> { entry ->
                                val route = entry.toRoute<Route.Note>()
                                val screenVm: NotesViewModel = remember { factory.notes() }
                                NotesScreen(
                                    vm = screenVm,
                                    navigateBack = ::goBack,
                                    decoy = decoy,
                                    initialNoteId = route.id,
                                )
                            }
                            composable<Route.Teachers> {
                                val screenVm: NotesViewModel = remember { factory.notes() }
                                TeachersScreen(vm = screenVm, navigateBack = ::goBack)
                            }
                            composable<Route.Archive> {
                                val screenVm: MoreViewModel = remember { factory.more() }
                                ArchiveScreen(vm = screenVm, navigateBack = ::goBack)
                            }
                            composable<Route.Backup> {
                                val screenVm: ToolsViewModel = remember { factory.tools() }
                                BackupScreen(vm = screenVm, navigateBack = ::goBack)
                            }
                            composable<Route.Diagnostics> {
                                val screenVm: ToolsViewModel = remember { factory.tools() }
                                DiagnosticsScreen(appVm = vm, toolsVm = screenVm, navigateBack = ::goBack)
                            }
                            composable<Route.Debug> {
                                DebugScreen(navigateBack = ::goBack)
                            }
                            composable<Route.Widgets> {
                                WidgetsScreen(navigateBack = ::goBack)
                            }
                            composable<Route.Analytics> {
                                val screenVm: GradesViewModel = remember { factory.grades() }
                                AnalyticsScreen(vm = screenVm, navigateBack = ::goBack)
                            }
                            composable<Route.Calculator> {
                                CalculatorScreen(navigateBack = ::goBack)
                            }
                            composable<Route.ReportCard> {
                                val screenVm: GradesViewModel = remember { factory.grades() }
                                val active by vm.activeAccount.collectAsStateWithLifecycle()
                                ReportCardScreen(
                                    vm = screenVm,
                                    studentName = active?.name.orEmpty(),
                                    studentClass = active?.grade.orEmpty(),
                                    school = active?.school.orEmpty(),
                                    navigateBack = ::goBack,
                                )
                            }
                            composable<Route.Tabel> {
                                val screenVm: GradesViewModel = remember { factory.grades() }
                                val active by vm.activeAccount.collectAsStateWithLifecycle()
                                ResultsScreen(
                                    vm = screenVm,
                                    studentName = active?.name.orEmpty(),
                                    studentClass = active?.grade.orEmpty(),
                                    school = active?.school.orEmpty(),
                                    accentSeed = settings.accentSeed,
                                    navigateBack = ::goBack,
                                )
                            }
                            composable<Route.ReportGenerator> {
                                val screenVm: GradesViewModel = remember { factory.grades() }
                                val active by vm.activeAccount.collectAsStateWithLifecycle()
                                ReportCardGeneratorScreen(
                                    vm = screenVm,
                                    studentName = active?.name.orEmpty(),
                                    studentClass = active?.grade.orEmpty(),
                                    school = active?.school.orEmpty(),
                                    accentSeed = settings.accentSeed,
                                    navigateBack = ::goBack,
                                )
                            }
                            composable<Route.Update> {
                                UpdateScreen(updater = updater, navigateBack = ::goBack)
                            }
                            composable<Route.Settings> {
                                SettingsScreen(
                                    vm = vm,
                                    navigate = ::navigate,
                                    navigateBack = ::goBack,
                                    updater = updater,
                                )
                            }
                            composable<Route.Privacy> {
                                PrivacyPolicyScreen(navigateBack = ::goBack)
                            }
                            composable<Route.Appearance> {
                                AppearanceScreen(vm = vm, navigateBack = ::goBack, navigate = ::navigate)
                            }
                            composable<Route.GradeSettings> {
                                GradeSettingsScreen(vm = vm, navigateBack = ::goBack)
                            }
                            composable<Route.Security> {
                                SecurityScreen(vm = vm, navigateBack = ::goBack)
                            }
                            composable<Route.Notifications> {
                                NotificationsSettingsScreen(vm = vm, navigateBack = ::goBack)
                            }
                            composable<Route.Data> {
                                val moreVm: MoreViewModel = remember { factory.more() }
                                DataScreen(vm = vm, more = moreVm, navigate = ::navigate, navigateBack = ::goBack)
                            }
                            composable<Route.Holiday> {
                                HolidayScreen(vm = vm, navigateBack = ::goBack)
                            }
                            composable<Route.DashboardSettings> {
                                DashboardSettingsScreen(vm = vm, navigateBack = ::goBack)
                            }
                            composable<Route.Demo> {
                                DemoModeScreen(vm = vm, navigateBack = ::goBack)
                            }
                            composable<Route.Subject> { entry ->
                                val route = entry.toRoute<Route.Subject>()
                                val screenVm: GradesViewModel = remember { factory.grades() }
                                SubjectDetailScreen(
                                    guid = route.guid,
                                    from = route.from,
                                    to = route.to,
                                    vm = screenVm,
                                    navigateBack = ::goBack,
                                )
                            }
                        }
                    }
                }

                val tutorialPages: List<TutorialPage> = when {
                    settings.tutorialDisabled -> emptyList()
                    current?.hasRoute(Route.Home::class) == true && !settings.tutorialHomeCompleted -> listOf(
                        TutorialPage("home_top", "Здесь можно быстро переключить профиль ребёнка, открыть поиск, уведомления и настройки."),
                        TutorialPage("home_new_grades", "Если новых оценок больше двух — этот блок можно листать в сторону, чтобы увидеть все."),
                        TutorialPage("nav_panel", "Переключайся между Главной, Дневником, Оценками и Ещё.", cardAbove = true),
                    )
                    current?.hasRoute(Route.Schedule::class) == true && !settings.tutorialScheduleCompleted -> listOf(
                        TutorialPage("schedule_days", "Листай расписание свайпами влево-вправо или переключай по одному дню стрелками."),
                        TutorialPage("schedule_lesson", "На любой урок можно нажать, чтобы открыть детали и найти тему урока в Google."),
                    )
                    current?.hasRoute(Route.Grades::class) == true && !settings.tutorialGradesCompleted -> listOf(
                        TutorialPage("grades_chip", "Нажми на любую оценку, чтобы узнать точную дату, тему урока и ФИО учителя."),
                        TutorialPage("grades_subject", "Нажми на сам предмет, чтобы открыть калькулятор оценок и проверить, как новые оценки изменят средний балл."),
                    )
                    else -> emptyList()
                }
                // Показываем только страницы, у которых есть якорь на экране:
                // например, шаг про урок в дневнике скрыт, если на день уроков нет.
                val shownTutorialPages = tutorialPages.filter {
                    TutorialAnchors.rects.containsKey(it.anchor)
                }
                val finishTutorial = {
                    val dest = current
                    vm.update {
                        when {
                            dest?.hasRoute(Route.Home::class) == true -> it.setTutorialHomeCompleted()
                            dest?.hasRoute(Route.Schedule::class) == true -> it.setTutorialScheduleCompleted()
                            dest?.hasRoute(Route.Grades::class) == true -> it.setTutorialGradesCompleted()
                        }
                    }
                }
                var tutorialStep by remember(tutorialPages, current) { mutableStateOf(0) }
                LaunchedEffect(tutorialPages, current) {
                    if (tutorialPages.isNotEmpty()) {
                        // Даём экрану разложиться, чтобы якоря успели зарегистрироваться.
                        androidx.compose.runtime.withFrameNanos { }
                        androidx.compose.runtime.withFrameNanos { }
                        // Ни одной цели на экране нет — обучение закрываем,
                        // чтобы подсказка не появлялась снова при каждом входе.
                        if (tutorialPages.none { TutorialAnchors.rects.containsKey(it.anchor) }) {
                            finishTutorial()
                        }
                    }
                }
                val pageIndex = tutorialStep.coerceIn(0, (shownTutorialPages.lastIndex).coerceAtLeast(0))
                val activePage = shownTutorialPages.getOrNull(pageIndex)
                if (activePage != null) {
                    FeatureTutorialOverlay(
                        pages = shownTutorialPages,
                        pageIndex = pageIndex,
                        onNext = {
                            if (pageIndex >= shownTutorialPages.lastIndex) {
                                tutorialStep = 0
                                finishTutorial()
                            } else {
                                tutorialStep = pageIndex + 1
                            }
                        },
                        onSkip = {
                            tutorialStep = 0
                            vm.update { it.setTutorialDisabled(true) }
                        },
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Rounded.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
        }
    }
}
