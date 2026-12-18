@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package ru.orbita.shared.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import ru.orbita.shared.core.DateTools
import ru.orbita.shared.core.minusDays
import ru.orbita.shared.core.plusDays
import ru.orbita.shared.domain.GradeCalculator
import ru.orbita.shared.domain.HolidayCalculator
import ru.orbita.shared.domain.PinnedLessons
import ru.orbita.shared.domain.model.Account
import ru.orbita.shared.domain.model.AppSettings
import ru.orbita.shared.domain.model.Grade
import ru.orbita.shared.domain.model.Lesson
import ru.orbita.shared.platform.openExternalUrl
import ru.orbita.shared.ui.theme.LocalCorner
import ru.orbita.shared.ui.theme.LocalGradeShape
import ru.orbita.shared.ui.theme.LocalNewGradeBorders
import ru.orbita.shared.ui.theme.LocalWallpaper
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Фон приложения: цвет Material 3 + необязательные обои с размытием и затемнением. */
@Composable
fun WallpaperBackground(settings: AppSettings) {
    val wallpaper = LocalWallpaper.current
    val scheme = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize().background(scheme.background)) {
        if (wallpaper.uri.isNotBlank()) {
            AsyncImage(
                model = wallpaper.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.40f,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(wallpaper.blur.coerceIn(0, 40).dp),
            )
            val dim = (wallpaper.dim / 100f).coerceIn(0.20f, 0.85f)
            Box(Modifier.fillMaxSize().background(scheme.background.copy(alpha = dim)))
        }
    }
}

@Composable
private fun homeCard(container: Color = MaterialTheme.colorScheme.surfaceContainerLow, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(LocalCorner.current),
        color = container,
        modifier = Modifier.fillMaxWidth(),
    ) { content() }
}

@Composable
fun HomeTab(
    vm: OrbitaViewModel,
    account: Account,
    settings: AppSettings,
    navigate: (String) -> Unit,
) {
    val data by vm.data.collectAsState()
    val subjects = remember(data.subjects, settings.subjectSort, settings.pinnedLessons) {
        vm.orderedSubjects(settings.subjectSort, settings.pinnedLessons)
    }
    val allGrades = remember(subjects) { subjects.flatMap { it.grades } }
    val average = remember(allGrades) { GradeCalculator.average(allGrades) }
    val newGrades = remember(allGrades) { allGrades.filter { it.isNew } }
    var weekStart by remember { mutableStateOf(DateTools.mondayOf(DateTools.today())) }
    var selectedDate by remember { mutableStateOf(DateTools.today()) }
    LaunchedEffect(weekStart) { vm.loadWeek(weekStart) }
    val scheme = MaterialTheme.colorScheme
    val today = DateTools.today()
    val hour = (kotlinx.datetime.Clock.System.now().toEpochMilliseconds() / 3600000L % 24L).toInt()
    val selectedLessons = data.weekLessons.filter { it.date == DateTools.format(selectedDate) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Верхняя панель: аватар, приветствие, поиск, уведомления.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(scheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(account.initials, color = scheme.onPrimary, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${DateTools.greeting(hour)}, ${account.shortName}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(
                        account.grade.takeIf { it.isNotBlank() },
                        if (data.loading) "Обновление…" else "Онлайн",
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { navigate("search") }) {
                Icon(Icons.Rounded.Search, contentDescription = "Поиск")
            }
            Box {
                IconButton(onClick = { navigate("grades") }) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Оценки")
                }
                if (newGrades.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(scheme.error),
                    )
                }
            }
        }

        // Объявления из публичного документа.
        data.announcements.forEach { item ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth().clickable {
                    val lower = item.url.lowercase()
                    if (lower.startsWith("https://")) {
                        openExternalUrl(item.url)
                    } else {
                        navigate(
                            when {
                                lower.contains("tabel") -> "grades"
                                lower.contains("schedule") -> "schedule"
                                lower.contains("notes") -> "notes"
                                else -> "tools"
                            },
                        )
                    }
                },
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(item.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }
        }

        // Лента дней недели с переключением недель.
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                weekStart = weekStart.minusDays(7)
                selectedDate = selectedDate.minusDays(7)
            }) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Предыдущая неделя") }
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (offset in 0..6) {
                    val date = weekStart.plusDays(offset.toLong())
                    val active = date == selectedDate
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) scheme.primary else scheme.surfaceContainerLow)
                            .clickable { selectedDate = date }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            DateTools.shortWeekdayByIndex(offset),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                        )
                        Text(
                            date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (active) scheme.onPrimary else scheme.onSurface,
                        )
                    }
                }
            }
            IconButton(onClick = {
                weekStart = weekStart.plusDays(7)
                selectedDate = selectedDate.plusDays(7)
            }) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Следующая неделя") }
        }

        // Быстрые переходы.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            QuickAction("Оценки", Icons.Rounded.Grade, Modifier.weight(1f)) { navigate("grades") }
            QuickAction("Дневник", Icons.Rounded.CalendarMonth, Modifier.weight(1f)) { navigate("schedule") }
            QuickAction("Заметки", Icons.Rounded.EditNote, Modifier.weight(1f)) { navigate("notes") }
            QuickAction("Поиск", Icons.Rounded.Search, Modifier.weight(1f)) { navigate("search") }
        }

        // Средний балл и новые оценки.
        homeCard(container = scheme.primaryContainer) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Средний балл", style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        GradeCalculator.format(average),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        color = scheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Прогноз: ${GradeCalculator.predicted(average)} · ${data.periodLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onPrimaryContainer,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
        }

        homeCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Новые оценки", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (newGrades.isNotEmpty()) {
                        TextButton(onClick = { vm.markAllSeen() }) { Text("Прочитать") }
                    }
                }
                if (newGrades.isEmpty()) {
                    Text("Новых оценок нет", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                } else {
                    newGrades.take(6).forEach { grade ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(grade.subject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOf(grade.date, grade.typeName).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            GradeChip(grade)
                        }
                    }
                    if (newGrades.size > 6) {
                        TextButton(onClick = { navigate("grades") }) { Text("Все оценки (${newGrades.size})") }
                    }
                }
            }
        }

        // Каникулы: даты, обратный отсчёт и волнистый прогресс Material 3.
        val holiday = remember(settings.holidayDate, settings.holidayName, today) {
            val ranges = HolidayCalculator.ranges(
                periods = emptyList(),
                today = today,
                customStart = DateTools.parseDate(settings.holidayDate),
                customName = settings.holidayName,
            )
            HolidayCalculator.currentOrNext(today, ranges)
        }
        if (holiday != null) {
            homeCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Каникулы: ${holiday.range.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (holiday.active) "Идут сейчас" else "Осталось ${holiday.days} дн.",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        "${DateTools.formatShort(holiday.range.start)} — ${DateTools.formatShort(holiday.range.end)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    WavyProgress(
                        progress = if (holiday.active) holiday.progress else 0.08f,
                        modifier = Modifier.fillMaxWidth().height(18.dp),
                    )
                }
            }
        }

        // Мои предметы: учителя и средний балл.
        homeCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Мои предметы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { navigate("grades") }) { Text("Все") }
                }
                if (subjects.isEmpty()) {
                    Text("Предметы появятся после синхронизации", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                } else {
                    subjects.take(8).forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { navigate("grades") },
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(scheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.subject.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    item.subject.teacher.ifBlank { "Учитель не указан" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                GradeCalculator.format(GradeCalculator.average(item.grades)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // Уроки на выбранный день.
        homeCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Уроки: ${DateTools.shortWeekday(selectedDate)}, ${DateTools.formatShort(selectedDate)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (selectedLessons.isEmpty()) {
                    Text("Уроков нет", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                } else {
                    selectedLessons.forEach { lesson ->
                        CompactLesson(lesson)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.primary,
        contentColor = scheme.onPrimary,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun CompactLesson(lesson: Lesson) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Text(
            lesson.timeBegin.ifBlank { lesson.number.toString() },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(46.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(lesson.subject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                listOfNotNull(
                    lesson.cabinet.takeIf { it.isNotBlank() }?.let { "Каб. $it" },
                    lesson.teacher.takeIf { it.isNotBlank() },
                ).joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WavyProgress(progress: Float, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val p = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val stroke = 5.dp.toPx()
        val center = size.height / 2f
        val amp = ((size.height - stroke) / 2f).coerceAtLeast(0f)
        val wavelength = 34.dp.toPx()
        val step = 2.dp.toPx()
        val filled = (size.width * p).coerceIn(0f, size.width)
        fun wavePath(endX: Float): Path {
            val path = Path()
            if (endX <= 0f) return path
            var x = 0f
            while (true) {
                val px = x.coerceAtMost(endX)
                val y = center + amp * sin((px / wavelength) * 2f * PI).toFloat()
                if (x == 0f) path.moveTo(px, y) else path.lineTo(px, y)
                if (px >= endX) break
                x += step
            }
            return path
        }
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(wavePath(size.width), track, style = style)
        if (filled > 0f) drawPath(wavePath(filled), primary, style = style)
    }
}

@Composable
private fun GradeChip(grade: Grade) {
    val (bg, fg) = pillColors(grade.value)
    val shape = LocalGradeShape.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .background(bg)
            .then(
                if (grade.isNew && LocalNewGradeBorders.current.chipEnabled) {
                    Modifier.border(LocalNewGradeBorders.current.chipWidth, Color(0xFFE53935), shape)
                } else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(grade.value.toString(), color = fg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

private fun pillColors(value: Int): Pair<Color, Color> = when (value) {
    5 -> Color(0xFF35D07F) to Color(0xFF04240F)
    4 -> Color(0xFFFFC53D) to Color(0xFF2A1B00)
    3 -> Color(0xFFFF9A4D) to Color(0xFF2C1500)
    2, 1 -> Color(0xFFFF6259) to Color(0xFF2A0200)
    else -> Color(0xFFB0A7B8) to Color(0xFF22103C)
}

@Composable
fun GradesTab(vm: OrbitaViewModel, settings: AppSettings, navigate: (String) -> Unit) {
    val data by vm.data.collectAsState()
    val subjects = remember(data.subjects, settings.subjectSort, settings.pinnedLessons) {
        vm.orderedSubjects(settings.subjectSort, settings.pinnedLessons)
    }
    val allGrades = remember(subjects) { subjects.flatMap { it.grades } }
    val average = remember(allGrades) { GradeCalculator.average(allGrades) }
    var selectedSubject by remember { mutableStateOf<SubjectWithGrades?>(null) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf(4) }
    val scheme = MaterialTheme.colorScheme
    val needed = remember(allGrades, target) { GradeCalculator.marksNeededForTarget(allGrades, target.toDouble()) }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Оценки",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            if (subjects.any { it.hasNewGrades }) {
                TextButton(onClick = { vm.markAllSeen() }) { Text("Прочитать") }
            }
            Box {
                IconButton(onClick = { sortMenuOpen = true }) {
                    Icon(Icons.Rounded.Sort, contentDescription = "Сортировка")
                }
                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                    listOf(1 to "По названию", 0 to "Новые оценки").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.second) },
                            leadingIcon = if (settings.subjectSort == option.first) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else null,
                            onClick = {
                                vm.update { setSubjectSort(option.first) }
                                sortMenuOpen = false
                            },
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(1 to "По названию", 0 to "Новые оценки").forEach { option ->
                FilterChip(
                    selected = settings.subjectSort == option.first,
                    onClick = { vm.update { setSubjectSort(option.first) } },
                    label = { Text(option.second) },
                )
            }
        }

        // Калькулятор прогноза среднего балла.
        Surface(
            shape = RoundedCornerShape(LocalCorner.current),
            color = scheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Калькулятор прогноза", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        "Средний: ${GradeCalculator.format(average)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Цель:", style = MaterialTheme.typography.bodySmall)
                    listOf(3, 4, 5).forEach { mark ->
                        FilterChip(
                            selected = target == mark,
                            onClick = { target = mark },
                            label = { Text(mark.toString()) },
                        )
                    }
                }
                Text(
                    when {
                        needed == null -> "Нет оценок для расчёта"
                        needed == 0 -> "Средний уже не ниже $target"
                        else -> "Нужно ещё $needed оценок «5» до среднего $target"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        if (subjects.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (data.loading) {
                    Text("Загрузка…", color = scheme.onSurfaceVariant)
                } else {
                    Text("Оценок пока нет", color = scheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(subjects, key = { it.subject.subjectGuid }) { item ->
                    SubjectCardV2(
                        item = item,
                        pinned = PinnedLessons.isPinned(settings.pinnedLessons, "g:" + item.subject.subjectGuid),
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
                            GradeChip(grade)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(grade.typeName.ifBlank { "Оценка" })
                                Text(
                                    listOfNotNull(
                                        grade.date,
                                        if (grade.weight != 1.0) "вес ${GradeCalculator.format(grade.weight)}" else null,
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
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
private fun SubjectCardV2(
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
                } else Modifier,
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
        // Порядок оценок уже задан сортировкой: «По названию» — от старых к новым,
        // «Новые оценки» — свежие первыми. Дополнительно не пересортировываем.
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(item.grades) { _, grade ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GradeChip(grade)
                    Text(grade.date.take(5), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ScheduleTab(vm: OrbitaViewModel) {
    val data by vm.data.collectAsState()
    val scheme = MaterialTheme.colorScheme
    var weekStart by remember { mutableStateOf(DateTools.mondayOf(DateTools.today())) }
    val initialPage = DateTools.dayIndex(DateTools.today())
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 7 })
    val scope = rememberCoroutineScope()
    LaunchedEffect(weekStart) { vm.loadWeek(weekStart) }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Дневник", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${DateTools.format(weekStart)} — ${DateTools.format(weekStart.plusDays(6))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { weekStart = weekStart.minusDays(7) }) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Предыдущая неделя")
            }
            IconButton(onClick = { weekStart = weekStart.plusDays(7) }) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Следующая неделя")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (offset in 0..6) {
                val date = weekStart.plusDays(offset.toLong())
                val active = pagerState.currentPage == offset
                val isToday = date == DateTools.today()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) scheme.primary else scheme.surfaceContainerLow)
                        .clickable { scope.launch { pagerState.animateScrollToPage(offset) } }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        DateTools.shortWeekdayByIndex(offset),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                    )
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (active) scheme.onPrimary else scheme.onSurface,
                    )
                    if (isToday) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (active) scheme.onPrimary else scheme.primary),
                        )
                    }
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(top = 8.dp),
        ) { page ->
            val date = weekStart.plusDays(page.toLong())
            val dateString = DateTools.format(date)
            val dayLessons = data.weekLessons.filter { it.date == dateString }.sortedBy { it.number }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        "${DateTools.weekdayName(date)}, ${DateTools.format(date)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (dayLessons.isEmpty()) {
                    item {
                        Text(
                            "Уроков нет",
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    items(dayLessons, key = { it.id }) { lesson ->
                        val lessonGrades = data.subjects
                            .flatMap { it.grades }
                            .filter { it.date == dateString && (it.subjectGuid == lesson.subjectGuid || it.subject == lesson.subject) }
                        LessonCardV2(
                            lesson = lesson,
                            grades = lessonGrades,
                            homeworkDone = lesson.id in data.homeworkDone,
                            onToggleHomework = { vm.toggleHomeworkDone(lesson.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonCardV2(
    lesson: Lesson,
    grades: List<Grade>,
    homeworkDone: Boolean,
    onToggleHomework: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(LocalCorner.current),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(46.dp)) {
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(lesson.number.toString(), fontWeight = FontWeight.Bold, color = scheme.onPrimaryContainer)
                }
                Spacer(Modifier.height(4.dp))
                Text(lesson.timeBegin, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text(lesson.timeEnd, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        lesson.subject,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    grades.forEach { grade -> GradeChip(grade) }
                }
                listOfNotNull(
                    lesson.teacher.takeIf { it.isNotBlank() },
                    lesson.cabinet.takeIf { it.isNotBlank() }?.let { "Каб. $it" },
                ).joinToString(" • ").takeIf { it.isNotBlank() }?.let { info ->
                    Text(info, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                if (lesson.topic.isNotBlank()) {
                    Text("Тема: ${lesson.topic}", style = MaterialTheme.typography.bodySmall)
                }
                if (lesson.homework.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = homeworkDone, onCheckedChange = { onToggleHomework() })
                        Text(
                            "ДЗ: ${lesson.homework}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (homeworkDone) scheme.onSurfaceVariant else scheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else if (lesson.marks.isNotEmpty()) {
                    Text("Оценки: ${lesson.marks.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun ToolsTab(vm: OrbitaViewModel, navigate: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Инструменты", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
        ToolsRow(Icons.Rounded.Grade, "Оценки и калькулятор прогноза", "Сортировка, закрепление, прогноз среднего") { navigate("grades") }
        ToolsRow(Icons.Rounded.CalendarMonth, "Дневник", "Расписание по дням и неделям") { navigate("schedule") }
        ToolsRow(Icons.Rounded.EditNote, "Заметки", "Личные заметки по учёбе") { navigate("notes") }
        ToolsRow(Icons.Rounded.Search, "Поиск", "Предметы, оценки, уроки и ДЗ") { navigate("search") }
        ToolsRow(Icons.Rounded.Description, "Табель PNG", "Сформировать и отправить табель") { vm.exportReportCardPng() }
        ToolsRow(Icons.Rounded.Palette, "Оформление", "Палитры, обои, обводки, сортировка") { navigate("settings") }
        ToolsRow(Icons.Rounded.Notifications, "Уведомления", "Фоновая проверка оценок") { navigate("notifications") }
        ToolsRow(Icons.Rounded.Settings, "Резервные копии", "Экспорт и импорт настроек") { navigate("backups") }
        ToolsRow(Icons.Rounded.Lock, "Безопасность", "PIN-код и Face ID / Touch ID") { navigate("security") }
        ToolsRow(Icons.Rounded.School, "Политика конфиденциальности", "Как хранятся данные") { navigate("privacy") }
    }
}

@Composable
private fun ToolsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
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
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun NotesTab(vm: OrbitaViewModel, onBack: () -> Unit) {
    val data by vm.data.collectAsState()
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
            Text("Заметки", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Заголовок") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Текст заметки") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Button(
                onClick = {
                    if (title.isNotBlank() || text.isNotBlank()) {
                        vm.addNote(title, text)
                        title = ""
                        text = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Добавить заметку") }
            if (data.notes.isEmpty()) {
                Text("Заметок пока нет", color = scheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
            } else {
                data.notes.forEach { note ->
                    Surface(shape = RoundedCornerShape(20.dp), color = scheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (note.text.isNotBlank()) {
                                    Text(note.text, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { vm.removeNote(note.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить заметку")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchTab(vm: OrbitaViewModel, settings: AppSettings, onBack: () -> Unit) {
    val data by vm.data.collectAsState()
    var query by remember { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme
    val q = query.trim().lowercase()
    val subjects = remember(data.subjects, settings.subjectSort, settings.pinnedLessons) {
        vm.orderedSubjects(settings.subjectSort, settings.pinnedLessons)
    }
    val foundSubjects = if (q.isBlank()) emptyList() else subjects.filter {
        it.subject.name.lowercase().contains(q) || it.subject.teacher.lowercase().contains(q)
    }
    val foundGrades = if (q.isBlank()) emptyList() else subjects.flatMap { it.grades }.filter {
        it.subject.lowercase().contains(q) || it.typeName.lowercase().contains(q) || it.date.contains(q)
    }.take(30)
    val foundLessons = if (q.isBlank()) emptyList() else data.weekLessons.filter {
        it.subject.lowercase().contains(q) || it.topic.lowercase().contains(q) ||
            it.homework.lowercase().contains(q) || it.teacher.lowercase().contains(q) ||
            it.cabinet.lowercase().contains(q)
    }.take(30)
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад") }
            Text("Поиск", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Предмет, оценка, тема или ДЗ") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            singleLine = true,
        )
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (q.isNotBlank() && foundSubjects.isEmpty() && foundGrades.isEmpty() && foundLessons.isEmpty()) {
                Text("Ничего не найдено", color = scheme.onSurfaceVariant)
            }
            if (foundSubjects.isNotEmpty()) {
                Text("Предметы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                foundSubjects.forEach { item ->
                    Surface(shape = RoundedCornerShape(18.dp), color = scheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.subject.name, fontWeight = FontWeight.SemiBold)
                                Text(item.subject.teacher, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            }
                            Text(GradeCalculator.format(GradeCalculator.average(item.grades)), color = scheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (foundGrades.isNotEmpty()) {
                Text("Оценки", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                foundGrades.forEach { grade ->
                    Surface(shape = RoundedCornerShape(18.dp), color = scheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(grade.subject, fontWeight = FontWeight.SemiBold)
                                Text(listOf(grade.date, grade.typeName).filter { it.isNotBlank() }.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            }
                            GradeChip(grade)
                        }
                    }
                }
            }
            if (foundLessons.isNotEmpty()) {
                Text("Уроки", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                foundLessons.forEach { lesson ->
                    Surface(shape = RoundedCornerShape(18.dp), color = scheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(lesson.subject, fontWeight = FontWeight.SemiBold)
                            Text(
                                listOf(lesson.date, lesson.topic, lesson.homework).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
