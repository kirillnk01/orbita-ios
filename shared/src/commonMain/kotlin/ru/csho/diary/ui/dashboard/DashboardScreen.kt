package ru.csho.diary.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import ru.csho.diary.ui.components.AppAlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.csho.diary.core.plusDays
import ru.csho.diary.core.minusDays
import ru.csho.diary.core.DateTools
import ru.csho.diary.core.FormatTools
import ru.csho.diary.domain.Greeting
import ru.csho.diary.domain.model.Account
import ru.csho.diary.domain.model.Lesson
import ru.csho.diary.ui.AppViewModel
import ru.csho.diary.ui.components.ActionPill
import ru.csho.diary.ui.components.AppCard
import ru.csho.diary.ui.components.bounceClick
import ru.csho.diary.ui.components.Avatar
import ru.csho.diary.ui.components.DemoChip
import ru.csho.diary.ui.components.EmptyState
import ru.csho.diary.ui.components.ErrorState
import ru.csho.diary.ui.components.LessonDetailSheet
import ru.csho.diary.ui.components.OfflineBanner
import ru.csho.diary.ui.components.OnlinePill
import ru.csho.diary.ui.components.SkeletonList
import ru.csho.diary.ui.theme.Sizes
import ru.csho.diary.ui.theme.Spacing
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ru.csho.diary.ui.theme.pill
import ru.csho.diary.ui.components.tutorialAnchor

/**
 * Главный экран — модульный дашборд. Порядок и видимость карточек хранятся
 * в DataStore, поэтому переживают перезапуск приложения.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    vm: AppViewModel,
    navigate: (String) -> Unit,
    decoy: Boolean,
) {
    val dashboard by vm.dashboard.collectAsStateWithLifecycle()
    val sync by vm.syncState.collectAsStateWithLifecycle()
    val online by vm.online.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val homeDate by vm.homeDate.collectAsStateWithLifecycle()
    val bells by vm.bells.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val account = dashboard.account
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val activeAccount by vm.activeAccount.collectAsStateWithLifecycle()
    val profileAccount = activeAccount ?: account
    val profileSid = profileAccount?.sid.orEmpty()
    val multipleChildren = profileSid.isNotBlank() && accounts.count { it.sid == profileSid } > 1
    val isParentProfile = Greeting.isParent(profileAccount, multipleChildren)
    val currentHour = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time.hour
    val greetingText = Greeting.forAccount(profileAccount, currentHour, multipleChildren)
    var profileMenu by rememberSaveable { mutableStateOf(false) }
    var childMenu by rememberSaveable { mutableStateOf(false) }
    var renameDialog by rememberSaveable { mutableStateOf(false) }
    var nameInput by rememberSaveable { mutableStateOf("") }

    var selected by remember { mutableStateOf<Lesson?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var pickingSubjects by rememberSaveable { mutableStateOf(false) }

    val grades = if (decoy) dashboard.newGrades.filter { it.value >= 4 } else dashboard.newGrades
    val listState = rememberLazyListState()
    // Баннер итогов четверти приходит из Flow чуть позже первого кадра.
    // LazyColumn якорит первый видимый элемент (дату), поэтому без прокрутки
    // вставленный сверху баннер остался бы за верхней границей списка.
    LaunchedEffect(announcements.isNotEmpty()) {
        if (announcements.isNotEmpty() && listState.firstVisibleItemIndex <= 1) {
            listState.scrollToItem(0)
        }
    }
    val selectedDate = DateTools.parseDate(homeDate) ?: DateTools.today()
    val isToday = selectedDate == DateTools.today()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val collapsedTitle = scrollBehavior.state.collapsedFraction > 0.5f

    val loading = sync.syncing && dashboard.lessons.isEmpty() && sync.lastSyncAt == 0L
    val failed = !loading && dashboard.lessons.isEmpty() && !online && sync.lastSyncAt == 0L

    val order = DashboardCardType.ordered(settings)
    val hidden = DashboardCardType.hidden(settings)
    val visible = order.filterNot { it.id in hidden }
    val cards = if (editing) order else visible

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                modifier = Modifier.tutorialAnchor("home_top"),
                // У родителя в заголовке три строки: приветствие, чип ребёнка и
                // дата с «онлайн» — стандартной высоты не хватает.
                expandedHeight = if (isParentProfile && !editing) 196.dp else TopAppBarDefaults.LargeAppBarExpandedHeight,
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (editing) {
                                    "Настройка главной"
                                } else {
                                    greetingText
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            if (settings.demoMode) {
                                Spacer(Modifier.width(Spacing.s))
                                DemoChip()
                            }
                        }
                        if (isParentProfile && !editing && !collapsedTitle && profileAccount != null) {
                            Box {
                                Row(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clip(MaterialTheme.shapes.pill)
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .clickable { childMenu = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        Greeting.childChip(profileAccount!!),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                DropdownMenu(
                                    expanded = childMenu,
                                    onDismissRequest = { childMenu = false },
                                ) {
                                    ProfileMenuItems(
                                        accounts = accounts,
                                        activeGuid = profileAccount!!.guid,
                                        onSelect = { item ->
                                            childMenu = false
                                            if (item.guid != profileAccount!!.guid) vm.switchAccount(item.guid)
                                        },
                                        onRename = {
                                            childMenu = false
                                            nameInput = if (isParentProfile) profileAccount!!.parentName.orEmpty()
                                            else profileAccount!!.name
                                            renameDialog = true
                                        },
                                        onAdd = {
                                            childMenu = false
                                            vm.logout()
                                        },
                                        onOpenMore = {
                                            childMenu = false
                                            navigate("more")
                                        },
                                    )
                                }
                            }
                        }
                        if (!collapsedTitle) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (editing) {
                                    "Стрелки меняют порядок, глаз скрывает карточку"
                                } else {
                                    listOfNotNull(
                                        account?.grade?.takeIf { it.isNotBlank() },
                                        DateTools.weekdayName(selectedDate) + ", " +
                                            DateTools.format(selectedDate),
                                    ).joinToString(" • ")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (!editing) {
                                Spacer(Modifier.width(Spacing.s))
                                OnlinePill(sync, online)
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (editing) {
                        IconButton(onClick = { editing = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть настройку")
                        }
                    } else {
                        Box {
                            Avatar(
                                initials = profileAccount?.initials ?: "Ц",
                                imagePath = settings.avatarPath,
                                modifier = Modifier
                                    .padding(start = Spacing.s)
                                    .clickable { profileMenu = true },
                            )
                            DropdownMenu(
                                expanded = profileMenu,
                                onDismissRequest = { profileMenu = false },
                            ) {
                                ProfileMenuItems(
                                    accounts = accounts,
                                    activeGuid = profileAccount?.guid,
                                    onSelect = { item ->
                                        profileMenu = false
                                        if (item.guid != profileAccount?.guid) vm.switchAccount(item.guid)
                                    },
                                    onRename = {
                                        profileMenu = false
                                        nameInput = if (isParentProfile) profileAccount?.parentName.orEmpty()
                                        else profileAccount?.name.orEmpty()
                                        renameDialog = true
                                    },
                                    onAdd = {
                                        profileMenu = false
                                        vm.logout()
                                    },
                                    onOpenMore = {
                                        profileMenu = false
                                        navigate("more")
                                    },
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (editing) {
                        IconButton(onClick = { vm.resetDashboard() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Сбросить порядок")
                        }
                    } else {
                        IconButton(onClick = { navigate("search") }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Поиск")
                        }
                        Box {
                            IconButton(onClick = { navigate("grades") }) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Оценки")
                            }
                            if (grades.isNotEmpty() && !decoy) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = Spacing.s, end = Spacing.s)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { editing = !editing },
                        modifier = Modifier.testTag("dashboard_edit"),
                    ) {
                        Icon(
                            if (editing) Icons.Rounded.Check else Icons.Rounded.Edit,
                            contentDescription = if (editing) "Готово" else "Редактировать главную",
                        )
                    }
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                loading -> SkeletonList(rows = 5)

                failed -> ErrorState(
                    message = "Нет сети и сохранённого расписания. Проверьте подключение и повторите.",
                    onRetry = { vm.refresh() },
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("diary_list"),
                    contentPadding = PaddingValues(bottom = Spacing.xxl + 64.dp),
                    verticalArrangement = Arrangement.spacedBy(Spacing.l),
                ) {
                    if (announcements.isNotEmpty()) {
                        item(key = "announcements") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.screen),
                                verticalArrangement = Arrangement.spacedBy(Spacing.s),
                            ) {
                                announcements.forEach { item ->
                                    AppCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bounceClick {
                                                val route = ru.csho.diary.ui.navigation.DeepLinkHandler.routeFor(item.url)
                                                if (route != null) {
                                                    navigate(route)
                                                } else {
                                                    ru.csho.diary.platform.platformOpenUrl(item.url)
                                                }
                                            },
                                        container = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.Campaign,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(Modifier.width(Spacing.m))
                                            Text(
                                                item.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Icon(
                                                Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Полоса дней недели — только отображение текущего дня,
                    // без стрелок, свайпа и переключения.
                    item(key = "date_strip") {
                        DashboardDateStrip(selected = selectedDate)
                    }

                    item(key = "offline") {
                        OfflineBanner(
                            sync = sync,
                            online = online,
                            onRefresh = { vm.refresh() },
                        )
                    }

                    if (editing) {
                        item(key = "edit_intro") {
                            AppCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.screen)
                                    .testTag("dashboard_edit_panel"),
                                container = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    "Карточки можно переставлять и скрывать",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Spacer(Modifier.height(Spacing.xs))
                                Text(
                                    "Изменения сохраняются автоматически. Скрытые карточки остаются здесь, " +
                                        "но не показываются на главной.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                )
                                Row {
                                    TextButton(
                                        onClick = { vm.resetDashboard() },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        ),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(Sizes.iconSm),
                                        )
                                        Spacer(Modifier.width(Spacing.xs))
                                        Text("Сбросить порядок")
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(
                                        onClick = { editing = false },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        ),
                                    ) { Text("Готово") }
                                }
                            }
                        }
                    }

                    if (!editing && cards.isEmpty()) {
                        item(key = "all_hidden") {
                            EmptyState(
                                title = "Все карточки скрыты",
                                message = "Верните нужные блоки в режиме настройки главной.",
                                action = "Настроить",
                                onAction = { editing = true },
                            )
                        }
                    }

                    items(cards, key = { it.id }) { type ->
                        val isHidden = type.id in hidden
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.screen)
                                .then(
                                    if (type == DashboardCardType.RECENT_GRADES) {
                                        Modifier.tutorialAnchor("home_new_grades")
                                    } else {
                                        Modifier
                                    },
                                )
                                .testTag("dashboard_card_${type.id}"),
                        ) {
                            if (editing) {
                                DashboardEditControls(
                                    type = type,
                                    index = order.indexOf(type),
                                    total = order.size,
                                    hidden = isHidden,
                                    onMoveUp = { vm.moveDashboardCard(type, -1) },
                                    onMoveDown = { vm.moveDashboardCard(type, 1) },
                                    onToggleVisible = { vm.toggleDashboardCard(type) },
                                )
                                Spacer(Modifier.height(Spacing.xs))
                            }
                            Box(modifier = Modifier.alpha(if (isHidden) 0.45f else 1f)) {
                                DashboardCardBody(
                                    type = type,
                                    dashboard = dashboard,
                                    grades = grades,
                                    bells = bells,
                                    pinned = settings.pinnedLessons,
                                    tracked = settings.trackedSubjects,
                                    onPickSubjects = { pickingSubjects = true },
                                    navigate = navigate,
                                    onOpenLesson = { selected = it },
                                    showReadGrades = !settings.autoMarkGradesRead,
                                    onMarkGradesRead = { vm.markGradesSeen() },
                                )
                            }
                        }
                    }

                    item(key = "sync") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.screen),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Обновлено: ${DateTools.humanDateTime(sync.lastSyncAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { vm.refresh() }) { Text("Обновить") }
                        }
                    }
                }
            }
        }
    }

    if (pickingSubjects) {
        SubjectPickerDialog(
            subjects = dashboard.subjects,
            tracked = settings.trackedSubjects,
            onDismiss = { pickingSubjects = false },
            onSave = { guids ->
                vm.setTrackedSubjects(guids)
                pickingSubjects = false
            },
        )
    }

    selected?.let { lesson ->
        LessonDetailSheet(
            lesson = lesson,
            onDismiss = { selected = null },
            onSaveNote = { note, photo -> vm.saveHomeworkNote(lesson, note, photo) },
        )
    }

    if (renameDialog && profileAccount != null) {
        AppAlertDialog(
            onDismissRequest = { renameDialog = false },
            title = { Text(if (isParentProfile) "Имя родителя" else "Имя профиля") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(if (isParentProfile) "Имя родителя" else "Имя") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    renameDialog = false
                    if (isParentProfile) vm.setParentName(profileAccount.guid, nameInput)
                    else vm.renameAccount(profileAccount.guid, nameInput)
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { renameDialog = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun ProfileMenuItems(
    accounts: List<Account>,
    activeGuid: String?,
    onSelect: (Account) -> Unit,
    onRename: () -> Unit,
    onAdd: () -> Unit,
    onOpenMore: () -> Unit,
) {
    accounts.forEach { item ->
        DropdownMenuItem(
            text = {
                Column {
                    Text(
                        item.name.ifBlank { "Ученик" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (item.guid == activeGuid) FontWeight.Bold else FontWeight.Normal,
                    )
                    val sub = listOfNotNull(
                        item.grade.takeIf { it.isNotBlank() },
                        item.parentName?.takeIf { it.isNotBlank() }?.let { "Родитель: $it" },
                    ).joinToString(" • ")
                    if (sub.isNotBlank()) {
                        Text(
                            sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            leadingIcon = { Avatar(initials = item.initials, size = 32) },
            trailingIcon = if (item.guid == activeGuid) {
                { Icon(Icons.Rounded.Check, contentDescription = "Текущий профиль") }
            } else {
                null
            },
            onClick = { onSelect(item) },
        )
    }
    HorizontalDivider()
    DropdownMenuItem(
        text = { Text("Изменить имя") },
        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
        onClick = onRename,
    )
    DropdownMenuItem(
        text = { Text("+ Добавить аккаунт") },
        leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
        onClick = onAdd,
    )
    DropdownMenuItem(
        text = { Text("Профиль и настройки") },
        leadingIcon = { Icon(Icons.Rounded.ManageAccounts, contentDescription = null) },
        onClick = onOpenMore,
    )
}

@Composable
private fun DashboardCardBody(
    type: DashboardCardType,
    dashboard: ru.csho.diary.domain.model.DashboardData,
    grades: List<ru.csho.diary.domain.model.Grade>,
    bells: List<ru.csho.diary.domain.model.BellTime>,
    pinned: String,
    tracked: String,
    onPickSubjects: () -> Unit,
    navigate: (String) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    showReadGrades: Boolean,
    onMarkGradesRead: () -> Unit,
) {
    when (type) {
        DashboardCardType.NEXT_LESSON -> NextLessonWidget(
            lesson = dashboard.nextLesson,
            hasLessons = dashboard.lessons.isNotEmpty(),
            onOpen = onOpenLesson,
            onSchedule = { navigate("schedule") },
        )

        DashboardCardType.STATS -> StatsWidget(
            average = dashboard.average,
            newGrades = grades.size,
            homeworkLeft = dashboard.homeworkLeft.size,
            onGrades = { navigate("grades") },
            onSchedule = { navigate("schedule") },
        )

        DashboardCardType.TOMORROW_HOMEWORK -> TomorrowHomeworkWidget(
            today = dashboard.lessons,
            tomorrow = dashboard.tomorrow,
            onOpen = onOpenLesson,
            onSchedule = { navigate("schedule") },
        )

        DashboardCardType.RECENT_GRADES -> RecentGradesWidget(
            grades = grades,
            onOpen = { navigate("grades") },
            showReadButton = showReadGrades && grades.isNotEmpty(),
            onMarkRead = onMarkGradesRead,
        )

        DashboardCardType.TODAY_SCHEDULE -> TodayScheduleWidget(
            lessons = dashboard.lessons,
            onOpen = onOpenLesson,
            onSchedule = { navigate("schedule") },
        )

        DashboardCardType.BELLS -> BellsWidget(bells = bells)

        DashboardCardType.TRACKED -> TrackedSubjectsWidget(
            tracked = tracked,
            subjects = dashboard.subjects,
            onPick = onPickSubjects,
            onOpenGrades = { navigate("grades") },
        )

        DashboardCardType.PINNED -> PinnedLessonsWidget(
            pinned = pinned,
            lessons = dashboard.lessons + dashboard.tomorrow + listOfNotNull(dashboard.nextLesson),
            onOpen = onOpenLesson,
            onSchedule = { navigate("schedule") },
        )

        DashboardCardType.HOLIDAY -> HolidayWidget(
            name = dashboard.holidayName,
            range = dashboard.holidayRange,
                        days = dashboard.holidayDays,
            active = dashboard.holidayActive,
            progress = dashboard.holidayProgress,
            onOpen = { navigate("holiday") },
        )
    }
}

/** Выбор предметов для виджета «Мои предметы». */
@Composable
private fun SubjectPickerDialog(
    subjects: List<ru.csho.diary.domain.model.Subject>,
    tracked: String,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val initial = remember(tracked) {
        tracked.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
    }
    var selected by remember(tracked) { mutableStateOf(initial.toSet()) }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Мои предметы") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (subjects.isEmpty()) {
                    Text(
                        "Список предметов ещё не загружен. Откройте дневник и обновите данные.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                subjects.forEach { subject ->
                    val checked = subject.subjectGuid in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = if (checked) {
                                    selected - subject.subjectGuid
                                } else {
                                    selected + subject.subjectGuid
                                }
                            }
                            .padding(vertical = Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Spacer(Modifier.width(Spacing.m))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                subject.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (subject.average > 0) {
                                Text(
                                    "средний ${FormatTools.number(subject.average, 2)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected.toList()) }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@Composable
private fun DashboardEditControls(
    type: DashboardCardType,
    index: Int,
    total: Int,
    hidden: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleVisible: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = Spacing.m, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                type.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (hidden) "Скрыта на главной" else "Показывается на главной",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onMoveUp, enabled = index > 0, modifier = Modifier.testTag("dashboard_move_up_${type.id}")) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Выше")
        }
        IconButton(
            onClick = onMoveDown,
            enabled = index < total - 1,
            modifier = Modifier.testTag("dashboard_move_down_${type.id}"),
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Ниже")
        }
        IconButton(onClick = onToggleVisible, modifier = Modifier.testTag("dashboard_hide_${type.id}")) {
            Icon(
                if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (hidden) "Показать карточку" else "Скрыть карточку",
            )
        }
    }
}

@Composable
private fun DashboardDateStrip(selected: LocalDate) {
    val monday = selected.minusDays((selected.dayOfWeek.ordinal + 1 - 1).toLong())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            (0..6).forEach { offset ->
                val date = monday.plusDays(offset.toLong())
                val isSelected = date == selected
                val isToday = date == DateTools.today()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .clip(MaterialTheme.shapes.medium)
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f)
                            },
                        )
                        .padding(vertical = Spacing.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        DateTools.shortWeekday(date),
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}