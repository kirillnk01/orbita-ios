package ru.csho.diary.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.csho.diary.core.DateTools
import ru.csho.diary.domain.model.BellTime
import ru.csho.diary.domain.model.Lesson
import ru.csho.diary.ui.ScheduleViewModel
import ru.csho.diary.ui.components.AppCard
import ru.csho.diary.ui.components.EmptyState
import ru.csho.diary.ui.components.GradePill
import ru.csho.diary.ui.components.HomeworkSection
import ru.csho.diary.ui.components.LessonDetailSheet
import ru.csho.diary.ui.components.SectionHeader
import ru.csho.diary.ui.components.SmallPill
import ru.csho.diary.ui.theme.Spacing
import ru.csho.diary.core.plusDays
import ru.csho.diary.core.minusDays
import ru.csho.diary.ui.components.encodeQuery
import ru.csho.diary.ui.components.tutorialAnchor
import ru.csho.diary.platform.platformOpenUrl
import ru.csho.diary.platform.platformToast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    vm: ScheduleViewModel,
    navigate: (String) -> Unit,
    decoy: Boolean,
) {
    val selected by vm.selectedDate.collectAsStateWithLifecycle()
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val week by vm.week.collectAsStateWithLifecycle()
    val bells by vm.bells.collectAsStateWithLifecycle()
    val nextHomework by vm.nextHomework.collectAsStateWithLifecycle()
    val selectedDate = DateTools.parseDate(selected) ?: DateTools.today()
    val monday = selectedDate.minusDays((selectedDate.dayOfWeek.ordinal + 1 - 1).toLong())
    var detail by remember { mutableStateOf<Lesson?>(null) }
    var addDialog by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(Unit) { vm.loadWeek() }
    // Ключ — только уроки выбранного дня. Обновление `week` после фонового
    // запроса не должно перезапускать загрузку и отменять её на полпути.
    androidx.compose.runtime.LaunchedEffect(lessons) {
        vm.loadNextHomework(lessons, week)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                LargeTopAppBar(
                    title = {
                        Column {
                            Text(
                                "Дневник",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                "${DateTools.format(monday)} — ${DateTools.format(monday.plusDays(6))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { vm.select(selectedDate.minusDays(1)) }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Предыдущий день")
                        }
                    },
                    actions = {
                        IconButton(onClick = { vm.select(selectedDate.plusDays(1)) }) {
                            Icon(Icons.Rounded.ArrowForward, contentDescription = "Следующий день")
                        }
                        IconButton(onClick = { navigate("search") }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Поиск")
                        }
                    },
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    // Свайп по содержимому переключает день (и неделю на границе).
                    .pointerInput(selectedDate) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                if (total > 80f) vm.select(selectedDate.minusDays(1))
                                else if (total < -80f) vm.select(selectedDate.plusDays(1))
                                total = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> total += dragAmount },
                        )
                    },
            ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Свайп по полосе дней переключает неделю.
                    .pointerInput(monday) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                if (total > 80f) vm.shiftWeek(-7)
                                else if (total < -80f) vm.shiftWeek(7)
                                total = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> total += dragAmount },
                        )
                    }
                    .padding(horizontal = Spacing.screen)
                    .tutorialAnchor("schedule_days"),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                (0..6).forEach { offset ->
                    val date = monday.plusDays(offset.toLong())
                    val active = date == selectedDate
                    val isToday = date == DateTools.today()
                    val dayLessons = week.filter { it.date == DateTools.format(date) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            )
                            .clickable { vm.select(date) }
                            .padding(vertical = Spacing.s),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            DateTools.shortWeekday(date),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                        if (isToday) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.primary,
                                    ),
                            )
                        } else if (dayLessons.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            )
                        } else {
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${DateTools.weekdayName(selectedDate)}, ${DateTools.format(selectedDate)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (selectedDate != DateTools.today()) {
                    TextButton(onClick = { vm.select(DateTools.today()) }) {
                        Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Сегодня")
                    }
                }
            }

            if (bells.isNotEmpty()) {
                LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(bells, key = { it.number }) { bell ->
                        SmallBell(bell)
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            if (lessons.isEmpty()) {
                EmptyState(
                    title = "Уроков нет",
                    message = "На этот день нет уроков или данные ещё не загружены. Потяните экран обновления или добавьте урок вручную.",
                    action = "Добавить урок",
                    onAction = { addDialog = true },
                )
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    lessons.forEachIndexed { index, lesson ->
                            LessonTimelineCard(
                                lesson = lesson,
                                decoy = decoy,
                                nextHomework = nextHomework[lesson.id],
                                onOpen = { detail = lesson },
                                modifier = if (index == 0) {
                                    Modifier.tutorialAnchor("schedule_lesson")
                                } else {
                                    Modifier
                                },
                            )
                        }
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeaderAction(
                    icon = Icons.Rounded.Add,
                    label = "Добавить урок",
                    modifier = Modifier.weight(1f),
                    onClick = { addDialog = true },
                )
                HeaderAction(
                    icon = Icons.Rounded.NotificationsActive,
                    label = "Напомнить",
                    modifier = Modifier.weight(1f),
                    onClick = { navigate("notifications") },
                )
            }
            Spacer(Modifier.height(96.dp))
            }
        }
    }

    detail?.let { lesson ->
        LessonDetailSheet(
            lesson = lesson,
            nextHomework = nextHomework[lesson.id],
            onDismiss = { detail = null },
            onSaveNote = { note, photo ->
                vm.saveHomeworkNote(lesson, note, photo)
            },
        )
    }

    if (addDialog) {
        AddLessonDialog(
            onDismiss = { addDialog = false },
            onAdd = { number, subject, cabinet, begin, end, homework ->
                vm.addLesson(number, subject, cabinet, begin, end, homework)
                addDialog = false
            },
        )
    }
}

@Composable
private fun SmallBell(bell: BellTime) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f),
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                bell.number.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(5.dp))
            Text(
                if (bell.start.isNotBlank() && bell.end.isNotBlank()) {
                    "${bell.start}–${bell.end}"
                } else {
                    bell.name.ifBlank { bell.start }
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LessonTimelineCard(
    lesson: Lesson,
    decoy: Boolean,
    onOpen: () -> Unit,
    nextHomework: String? = null,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(lesson.id) { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val today = lesson.previousHomework.trim().takeIf { it.isNotEmpty() }
    // `HOMEWORK` этого урока — задание к следующему уроку. Если портал
    // его ещё не заполнил, подстрахуемся значением `HOMEWORK_PREVIOUS`
    // следующего урока того же предмета.
    val next = lesson.homework.trim().ifEmpty { nextHomework?.trim().orEmpty() }
    AppCard(
        modifier = modifier.fillMaxWidth(),
        onClick = { expanded = !expanded },
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                modifier = Modifier.width(68.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    lesson.number.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (lesson.timeRange.isNotBlank()) {
                    Text(
                        lesson.timeRange,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        lesson.subject,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val markNumbers = lesson.markNumbers
                    if (!decoy && markNumbers.isNotEmpty()) {
                        GradePill(
                            value = markNumbers.min(),
                            label = markNumbers.joinToString("/"),
                            compact = true,
                        )
                    }
                }
                val subtitle = lesson.teacher.takeIf { it.isNotBlank() }.orEmpty()
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (lesson.topic.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        lesson.topic,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (lesson.isCustom) {
                        SmallPill(
                            "своё",
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Свернуть" else "Раскрыть задание",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(20.dp),
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        today?.let {
                            HomeworkSection(
                                "Домашнее задание на сегодня",
                                it,
                                bold = true,
                                maxLines = Int.MAX_VALUE,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(it))
                                    platformToast("Домашнее задание скопировано")
                                },
                            )
                        }
                        HomeworkSection(
                            "Домашнее задание на следующий урок",
                            next.ifEmpty { "Пока ничего не задано" },
                            muted = next.isBlank(),
                            maxLines = Int.MAX_VALUE,
                            onCopy = if (next.isNotBlank()) {
                                {
                                    clipboard.setText(AnnotatedString(next))
                                    platformToast("Домашнее задание скопировано")
                                }
                            } else {
                                null
                            },
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (lesson.topic.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        platformOpenUrl(
                                            "https://www.google.com/search?q=" +
                                                encodeQuery("${lesson.subject} ${lesson.topic}".trim()),
                                        )
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Найти тему в Google", maxLines = 1)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = onOpen) {
                                Icon(
                                    Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Заметка")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun AddLessonDialog(
    onDismiss: () -> Unit,
    onAdd: (Int, String, String, String, String, String) -> Unit,
) {
    var number by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    val cabinet = ""
    var begin by remember { mutableStateOf("") }
    var end by remember { mutableStateOf("") }
    var homework by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Свой урок") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Урок сохранится только на устройстве и не отправится в школу.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it.filter(Char::isDigit).take(2) },
                        label = { Text("№") },
                        singleLine = true,
                        modifier = Modifier.width(80.dp),
                    )
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Предмет") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = begin,
                        onValueChange = { begin = it.take(5) },
                        label = { Text("Начало") },
                        placeholder = { Text("08:30") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it.take(5) },
                        label = { Text("Конец") },
                        placeholder = { Text("09:10") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = homework,
                    onValueChange = { homework = it },
                    label = { Text("Домашнее задание") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        number.toIntOrNull() ?: 0,
                        subject.ifBlank { "Свой урок" },
                        cabinet,
                        begin,
                        end,
                        homework,
                    )
                },
                enabled = subject.isNotBlank(),
            ) { Text("Добавить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
