package ru.csho.diary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.csho.diary.core.DateTools
import ru.csho.diary.domain.GradeCalculator
import ru.csho.diary.domain.ReportCardAspect
import ru.csho.diary.domain.ReportCardBuilder
import ru.csho.diary.domain.ReportCardMode
import ru.csho.diary.domain.ReportCardStyle
import ru.csho.diary.domain.ReportPeriodOption
import ru.csho.diary.domain.model.Grade
import ru.csho.diary.platform.platformSaveImageToGallery
import ru.csho.diary.platform.platformShareFile
import ru.csho.diary.ui.GradesViewModel
import ru.csho.diary.ui.components.AppCard
import ru.csho.diary.ui.components.AppLogo
import ru.csho.diary.ui.components.BouncyFilterChip
import ru.csho.diary.ui.components.BouncySwitch
import ru.csho.diary.ui.components.PillButton
import ru.csho.diary.ui.components.SectionHeader
import ru.csho.diary.ui.components.graphicsLayerPng
import ru.csho.diary.ui.theme.LocalAppIconDark
import ru.csho.diary.ui.theme.Spacing
import ru.csho.diary.ui.theme.appColorScheme
import ru.csho.diary.ui.theme.pill

/**
 * Генератор табеля успеваемости: живой предпросмотр карточки, выбор периода
 * и предметов, формат под сторис/пост/квадрат и экспорт PNG.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportCardGeneratorScreen(
    vm: GradesViewModel,
    studentName: String,
    studentClass: String,
    school: String,
    accentSeed: Int,
    navigateBack: () -> Unit,
    embedded: Boolean = false,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    LaunchedEffect(Unit) { vm.ensureLoaded() }

    var modeOrdinal by rememberSaveable { mutableIntStateOf(0) }
    var quarterIndex by rememberSaveable { mutableIntStateOf(-1) }
    var semesterIndex by rememberSaveable { mutableIntStateOf(-1) }
    var aspectOrdinal by rememberSaveable { mutableIntStateOf(0) }
    var styleOrdinal by rememberSaveable { mutableIntStateOf(0) }
    var showName by rememberSaveable { mutableStateOf(true) }
    var showClass by rememberSaveable { mutableStateOf(true) }
    var showAverage by rememberSaveable { mutableStateOf(true) }
    var antiRepeat by rememberSaveable { mutableStateOf(true) }
    var showEmptySubjects by rememberSaveable { mutableStateOf(false) }
    var subjectsExpanded by rememberSaveable { mutableStateOf(true) }
    var exporting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val setSaver = listSaver<Set<String>, String>(
        save = { it.toList() },
        restore = { it.toSet() },
    )
    var quarterSelection by rememberSaveable(stateSaver = setSaver) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var semesterSelection by rememberSaveable(stateSaver = setSaver) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var allSelection by rememberSaveable(stateSaver = setSaver) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var quarterTouched by rememberSaveable { mutableStateOf(false) }
    var semesterTouched by rememberSaveable { mutableStateOf(false) }
    var allTouched by rememberSaveable { mutableStateOf(false) }

    val mode = ReportCardMode.entries[modeOrdinal.coerceIn(0, ReportCardMode.entries.lastIndex)]
    val aspect = ReportCardAspect.entries[aspectOrdinal.coerceIn(0, ReportCardAspect.entries.lastIndex)]
    val style = ReportCardStyle.entries[styleOrdinal.coerceIn(0, ReportCardStyle.entries.lastIndex)]

    val options = remember(state.periods, mode) {
        val raw = ReportCardBuilder.periodOptions(state.periods, mode)
        if (mode == ReportCardMode.QUARTER) {
            // Чипы четвертей — строго 1, 2, 3, 4.
            raw.sortedWith(
                compareBy(
                    { it.label.substringBefore(' ').toIntOrNull() ?: 99 },
                    { it.dateBegin },
                ),
            )
        } else {
            raw
        }
    }
    // По умолчанию — актуальный период с оценками (или последний с оценками).
    LaunchedEffect(options, state.all, mode) {
        if (options.isNotEmpty()) {
            val def = defaultPeriodIndex(options, state.all)
            when (mode) {
                ReportCardMode.QUARTER ->
                    if (quarterIndex < 0 || quarterIndex >= options.size) quarterIndex = def
                ReportCardMode.SEMESTER ->
                    if (semesterIndex < 0 || semesterIndex >= options.size) semesterIndex = def
                ReportCardMode.ALL -> Unit
            }
        }
    }
    val qIndex = quarterIndex.coerceIn(0, options.lastIndex.coerceAtLeast(0))
    val sIndex = semesterIndex.coerceIn(0, options.lastIndex.coerceAtLeast(0))
    val selectedOption = when (mode) {
        ReportCardMode.QUARTER -> options.getOrNull(qIndex)
        ReportCardMode.SEMESTER -> options.getOrNull(sIndex)
        ReportCardMode.ALL -> null
    }

    val sources = remember(state.subjects, state.all) {
        ReportCardBuilder.sourceSubjects(state.subjects, state.all)
    }
    val visibleSources = remember(sources, antiRepeat) {
        if (antiRepeat) ReportCardBuilder.dedupeSimilarSubjects(sources) else sources
    }
    val allKeys = remember(visibleSources) {
        visibleSources.map { ReportCardBuilder.normalizeSubjectKey(it.name) }.toSet()
    }
    val activeSelection = when (mode) {
        ReportCardMode.QUARTER -> quarterSelection
        ReportCardMode.SEMESTER -> semesterSelection
        ReportCardMode.ALL -> allSelection
    }
    val activeTouched = when (mode) {
        ReportCardMode.QUARTER -> quarterTouched
        ReportCardMode.SEMESTER -> semesterTouched
        ReportCardMode.ALL -> allTouched
    }
    val visibleKeys = if (activeTouched) activeSelection else allKeys
    val selectedKeys = if (activeTouched) activeSelection else null
    val selectedCount = allKeys.count { it in visibleKeys }

    val table = remember(
        mode,
        selectedOption,
        options,
        sources,
        state.totals,
        selectedKeys,
        antiRepeat,
        showEmptySubjects,
    ) {
        ReportCardBuilder.buildTable(
            mode = mode,
            selectedOption = selectedOption,
            allOptions = options,
            sources = sources,
            totals = state.totals,
            selectedKeys = selectedKeys,
            antiRepeat = antiRepeat,
            hideWithoutMark = !showEmptySubjects,
        )
    }

    val lightScheme = remember(accentSeed) { appColorScheme(accentSeed, dark = false) }
    val darkScheme = remember(accentSeed) { appColorScheme(accentSeed, dark = true) }
    val scheme = when (style) {
        ReportCardStyle.APP -> MaterialTheme.colorScheme
        ReportCardStyle.LIGHT -> lightScheme
        ReportCardStyle.DARK -> darkScheme
    }
    val previewIconDark = when (style) {
        ReportCardStyle.APP -> LocalAppIconDark.current
        ReportCardStyle.LIGHT -> false
        ReportCardStyle.DARK -> true
    }
    val emptyText = when {
        sources.isEmpty() -> "Оценок пока нет — табель заполнится после синхронизации"
        selectedCount == 0 -> "Выберите хотя бы один предмет"
        table.rows.isEmpty() && !showEmptySubjects -> "Нет оценок за выбранный период"
        else -> "Выберите хотя бы один предмет"
    }
    val gridCols = ReportCardBuilder.gridColumns(table, aspect)
    val rowCount = ReportCardBuilder.gridRowsCount(table.rows.size, gridCols)
    val ratio = if (aspect.fixed) {
        aspect.widthRatio / aspect.heightRatio
    } else {
        val estimatedHeight = 340f + rowCount * 34f + if (table.columns.size > 1) 24f else 0f
        340f / estimatedHeight
    }

    fun updateSelection(next: Set<String>) {
        when (mode) {
            ReportCardMode.QUARTER -> {
                quarterSelection = next
                quarterTouched = true
            }
            ReportCardMode.SEMESTER -> {
                semesterSelection = next
                semesterTouched = true
            }
            ReportCardMode.ALL -> {
                allSelection = next
                allTouched = true
            }
        }
    }

    fun toggleSubject(key: String) {
        val base = if (activeTouched) activeSelection else allKeys
        updateSelection(if (key in base) base - key else base + key)
    }

    fun export(share: Boolean) {
        if (exporting) return
        exporting = true
        message = null
        scope.launch {
            val bytes = runCatching { graphicsLayerPng(graphicsLayer) }.getOrNull()
            exporting = false
            if (bytes == null) {
                message = "Не удалось подготовить картинку"
                return@launch
            }
            val fileName = "orbita-tabel-${DateTools.nowMillis()}.png"
            if (share) {
                val ok = runCatching { platformShareFile(fileName, "image/png", bytes) }.getOrDefault(false)
                message = if (ok) "Открываю «Поделиться»" else "Не удалось открыть «Поделиться»"
            } else {
                val ok = runCatching { platformSaveImageToGallery(fileName, bytes) }.getOrDefault(false)
                message = if (ok) "Табель готов — сохраните картинку" else "Не удалось сохранить табель"
            }
        }
    }

    Column(
        modifier = if (embedded) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        },
    ) {
        if (!embedded) {
            ScreenTopBar("Генератор табеля", navigateBack)
        }
        Text(
            "Живой предпросмотр: настройте период, предметы и формат — карточка обновится сразу.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.screen),
        )
        Spacer(Modifier.height(Spacing.m))

        // Живой предпросмотр.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(Spacing.m),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val maxPreviewHeight = 460.dp
                val displayWidth = minOf(maxWidth, maxPreviewHeight * ratio)
                val displayHeight = displayWidth / ratio
                ReportCardPreviewCard(
                    table = table,
                    scheme = scheme,
                    studentName = studentName,
                    studentClass = studentClass,
                    school = school,
                    showName = showName,
                    showClass = showClass,
                    showAverage = showAverage,
                    emptyText = emptyText,
                    gridCols = gridCols,
                    iconDark = previewIconDark,
                    modifier = Modifier
                        .drawWithContent {
                            graphicsLayer.record { this@drawWithContent.drawContent() }
                            drawLayer(graphicsLayer)
                        }
                        .width(displayWidth)
                        .height(displayHeight),
                )
            }
        }

        // Период.
        SectionHeader(title = "Период")
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen),
        ) {
            ReportCardMode.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = mode == item,
                    onClick = { modeOrdinal = item.ordinal },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = ReportCardMode.entries.size),
                    label = {
                        Text(item.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    },
                )
            }
        }
        if (mode != ReportCardMode.ALL && options.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.s))
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screen),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                options.forEachIndexed { index, option ->
                    val selected = if (mode == ReportCardMode.QUARTER) index == qIndex else index == sIndex
                    BouncyFilterChip(
                        selected = selected,
                        onClick = {
                            if (mode == ReportCardMode.QUARTER) quarterIndex = index
                            else semesterIndex = index
                        },
                        label = {
                            Text(option.title, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        },
                    )
                }
            }
        }

        // Формат картинки.
        SectionHeader(title = "Формат картинки")
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            ReportCardAspect.entries.forEach { item ->
                BouncyFilterChip(
                    selected = aspect == item,
                    onClick = { aspectOrdinal = item.ordinal },
                    label = {
                        Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    },
                )
            }
        }

        // Стиль карточки.
        SectionHeader(title = "Стиль карточки")
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            ReportCardStyle.entries.forEach { item ->
                BouncyFilterChip(
                    selected = style == item,
                    onClick = { styleOrdinal = item.ordinal },
                    label = {
                        Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    },
                )
            }
        }

        // Приватность.
        SectionHeader(title = "Приватность")
        AppCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen),
        ) {
            GeneratorToggleRow(
                title = "Показывать ФИО",
                subtitle = "Имя и фамилия ученика в шапке табеля",
                checked = showName,
                onChange = { showName = it },
            )
            GeneratorToggleRow(
                title = "Показывать класс и школу",
                subtitle = "Класс и образовательная организация",
                checked = showClass,
                onChange = { showClass = it },
            )
            GeneratorToggleRow(
                title = "Показывать средний балл",
                subtitle = "Общий средний балл и средние по предметам",
                checked = showAverage,
                onChange = { showAverage = it },
            )
        }

        // Предметы.
        SectionHeader(title = "Предметы")
        AppCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { subjectsExpanded = !subjectsExpanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Выбрано: $selectedCount из ${allKeys.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (subjectsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (subjectsExpanded) "Свернуть" else "Раскрыть",
                )
            }
            if (subjectsExpanded) {
                if (visibleSources.isEmpty()) {
                    Text(
                        "Предметы появятся после синхронизации.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                visibleSources.forEach { src ->
                    val key = ReportCardBuilder.normalizeSubjectKey(src.name)
                    val checked = key in visibleKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggleSubject(key) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            src.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (visibleSources.isNotEmpty()) {
                    Row {
                        TextButton(onClick = { updateSelection(allKeys) }) { Text("Все") }
                        TextButton(onClick = { updateSelection(emptySet()) }) { Text("Ничего") }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            GeneratorToggleRow(
                title = "Скрывать дубли предметов",
                subtitle = "Объединяет похожие названия, например два варианта иностранного языка",
                checked = antiRepeat,
                onChange = { antiRepeat = it },
            )
            GeneratorToggleRow(
                title = "Показывать предметы без оценок",
                subtitle = "Добавлять строки с прочерком за период",
                checked = showEmptySubjects,
                onChange = { showEmptySubjects = it },
            )
        }

        Spacer(Modifier.height(Spacing.l))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            PillButton(
                onClick = { export(false) },
                enabled = !exporting,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Сохранить", maxLines = 1)
            }
            PillButton(
                onClick = { export(true) },
                enabled = !exporting,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Поделиться", maxLines = 1)
            }
        }
        if (message != null) {
            Spacer(Modifier.height(Spacing.s))
            Text(
                message.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screen),
            )
        }
        Spacer(Modifier.height(Spacing.xl))
    }
}

private fun periodHasGrades(option: ReportPeriodOption, grades: List<Grade>): Boolean {
    val start = DateTools.parseDate(option.dateBegin)
    val end = DateTools.parseDate(option.dateEnd)
    return grades.any { grade ->
        if (grade.isDeleted) return@any false
        val date = DateTools.parseDate(grade.date)
        date == null || start == null || end == null || (date >= start && date <= end)
    }
}

private fun defaultPeriodIndex(options: List<ReportPeriodOption>, grades: List<Grade>): Int {
    if (options.isEmpty()) return 0
    val today = DateTools.today()
    val current = options.indexOfFirst { option ->
        val start = DateTools.parseDate(option.dateBegin)
        val end = DateTools.parseDate(option.dateEnd)
        start != null && end != null && today >= start && today <= end && periodHasGrades(option, grades)
    }
    if (current >= 0) return current
    val withGrades = options.indexOfLast { periodHasGrades(it, grades) }
    return if (withGrades >= 0) withGrades else 0
}

@Composable
private fun GeneratorToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(Spacing.s))
        BouncySwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ReportCardPreviewCard(
    table: ru.csho.diary.domain.ReportCardTable,
    scheme: ColorScheme,
    studentName: String,
    studentClass: String,
    school: String,
    showName: Boolean,
    showClass: Boolean,
    showAverage: Boolean,
    emptyText: String,
    gridCols: Int,
    iconDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.background)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppLogo(size = 32.dp, darkOverride = iconDark)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Табель успеваемости",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    table.periodLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            table.badge?.let { badge ->
                Surface(
                    color = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    shape = MaterialTheme.shapes.pill,
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        if (showName) {
            Spacer(Modifier.height(8.dp))
            Text(
                studentName.ifBlank { "Ученик" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showClass) {
            val sub = listOf(studentClass, school).filter { it.isNotBlank() }.joinToString(" • ")
            if (sub.isNotBlank()) {
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))

        if (table.rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        } else {
            val rowColumns = if (gridCols == 2) {
                val half = (table.rows.size + 1) / 2
                listOf(table.rows.take(half), table.rows.drop(half))
            } else {
                listOf(table.rows)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Top,
            ) {
                rowColumns.forEach { rows ->
                    rows.forEach { row ->
                        PreviewMarkRow(
                            name = row.name,
                            marks = row.marks,
                            average = row.average.takeIf { it > 0 }?.let { GradeCalculator.format(it) } ?: "—",
                            finalMark = row.finalMark,
                            scheme = scheme,
                            showAverage = showAverage,
                            compact = gridCols == 2,
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
        if (showAverage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Средний балл",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (table.overallAverage > 0) GradeCalculator.format(table.overallAverage) else "—",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.primary,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            ReportCardBuilder.FOOTER,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = scheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PreviewMarkRow(
    name: String,
    marks: List<Int?>,
    average: String,
    finalMark: Int?,
    scheme: ColorScheme,
    showAverage: Boolean,
    compact: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            name,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            marks.forEach { mark ->
                Text(
                    mark?.toString() ?: "–",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (mark != null) FontWeight.Bold else FontWeight.Normal,
                    color = if (mark != null) scheme.onSurface else scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(16.dp),
                )
            }
        }
        if (showAverage && !compact) {
            Text(
                average,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(30.dp),
            )
        }
        Text(
            finalMark?.toString() ?: "–",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = scheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(22.dp),
        )
    }
}
