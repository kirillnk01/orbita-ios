package ru.csho.diary.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.csho.diary.domain.ReportCardAspect
import ru.csho.diary.domain.ReportCardBuilder
import ru.csho.diary.domain.ReportCardMode
import ru.csho.diary.domain.ReportCardStyle
import ru.csho.diary.ui.GradesViewModel
import ru.csho.diary.ui.components.AppCard
import ru.csho.diary.ui.components.BouncyFilterChip
import ru.csho.diary.ui.components.BouncySwitch
import ru.csho.diary.ui.components.PillButton
import ru.csho.diary.ui.components.SectionHeader
import ru.csho.diary.ui.report.ReportCardColors
import ru.csho.diary.ui.report.ReportCardRenderInput
import ru.csho.diary.ui.report.ReportCardRenderer
import ru.csho.diary.ui.theme.LocalAppIconDark
import ru.csho.diary.ui.theme.Spacing
import ru.csho.diary.ui.theme.appColorScheme
import java.io.File

private const val PREVIEW_WIDTH = 720

/**
 * Генератор табеля успеваемости: живой предпросмотр карточки, выбор периода
 * и предметов, формат под сторис/пост/квадрат и экспорт PNG в галерею.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { vm.ensureLoaded() }

    var modeOrdinal by rememberSaveable { mutableIntStateOf(0) }
    var quarterIndex by rememberSaveable { mutableIntStateOf(0) }
    var semesterIndex by rememberSaveable { mutableIntStateOf(0) }
    var aspectOrdinal by rememberSaveable { mutableIntStateOf(0) }
    var styleOrdinal by rememberSaveable { mutableIntStateOf(0) }
    var showName by rememberSaveable { mutableStateOf(true) }
    var showClass by rememberSaveable { mutableStateOf(true) }
    var showAverage by rememberSaveable { mutableStateOf(true) }
    var antiRepeat by rememberSaveable { mutableStateOf(true) }
    var showEmptySubjects by rememberSaveable { mutableStateOf(false) }
    var subjectsExpanded by rememberSaveable { mutableStateOf(true) }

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

    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val mode = ReportCardMode.entries[modeOrdinal.coerceIn(0, ReportCardMode.entries.lastIndex)]
    val aspect = ReportCardAspect.entries[aspectOrdinal.coerceIn(0, ReportCardAspect.entries.lastIndex)]
    val style = ReportCardStyle.entries[styleOrdinal.coerceIn(0, ReportCardStyle.entries.lastIndex)]

    val options = remember(state.periods, mode) {
        ReportCardBuilder.periodOptions(state.periods, mode)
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

    val appScheme = MaterialTheme.colorScheme
    val lightScheme = remember(accentSeed) { appColorScheme(accentSeed, dark = false) }
    val darkScheme = remember(accentSeed) { appColorScheme(accentSeed, dark = true) }
    val scheme = when (style) {
        ReportCardStyle.APP -> appScheme
        ReportCardStyle.LIGHT -> lightScheme
        ReportCardStyle.DARK -> darkScheme
    }
    val colors = ReportCardColors(
        background = scheme.background.toArgb(),
        surface = scheme.surfaceContainerLow.toArgb(),
        surfaceVariant = scheme.surfaceVariant.toArgb(),
        onSurface = scheme.onSurface.toArgb(),
        onSurfaceVariant = scheme.onSurfaceVariant.toArgb(),
        primary = scheme.primary.toArgb(),
        primaryContainer = scheme.primaryContainer.toArgb(),
        onPrimaryContainer = scheme.onPrimaryContainer.toArgb(),
        outline = scheme.outlineVariant.toArgb(),
    )
    val emptyText = when {
        sources.isEmpty() -> "Оценок пока нет — табель заполнится после синхронизации"
        selectedCount == 0 -> "Выберите хотя бы один предмет"
        table.rows.isEmpty() && !showEmptySubjects -> "Нет оценок за выбранный период"
        else -> "Выберите хотя бы один предмет"
    }
    val renderInput = ReportCardRenderInput(
        table = table,
        studentName = studentName,
        studentClass = studentClass,
        school = school,
        showName = showName,
        showClass = showClass,
        showAverage = showAverage,
        aspect = aspect,
        colors = colors,
        emptyText = emptyText,
    )

    val darkLogo = LocalAppIconDark.current

    LaunchedEffect(renderInput, darkLogo) {
        val bitmap = withContext(Dispatchers.Default) {
            runCatching {
                ReportCardRenderer.render(context.applicationContext, renderInput, PREVIEW_WIDTH, darkLogo)
            }.getOrNull()
        }
        if (bitmap != null) preview = bitmap.asImageBitmap()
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
        val input = renderInput
        val ctx = context
        scope.launch {
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    val bitmap = ReportCardRenderer.render(ctx.applicationContext, input, ReportCardRenderer.WIDTH, darkLogo)
                    if (share) {
                        saveForShare(ctx, bitmap)
                    } else {
                        if (!saveToGallery(ctx, bitmap)) error("Не удалось сохранить картинку")
                        null
                    }
                }
            }
            exporting = false
            outcome.onSuccess { uri ->
                if (share) {
                    if (uri != null) {
                        runCatching { shareReportImage(ctx, uri) }
                        message = "Открываю «Поделиться»"
                    }
                } else {
                    message = "Табель сохранён в галерею"
                    Toast.makeText(ctx, "Табель сохранён в галерею", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                message = "Не получилось сохранить табель"
                Toast.makeText(ctx, "Не получилось сохранить табель", Toast.LENGTH_SHORT).show()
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
            val bitmap = preview
            if (bitmap == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val ratio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)
                    val maxPreviewHeight = 440.dp
                    val displayWidth = minOf(maxWidth, maxPreviewHeight * ratio)
                    val displayHeight = displayWidth / ratio
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Предпросмотр табеля",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(displayWidth, displayHeight)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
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
                        Text(
                            item.label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                )
            }
        }
        if (mode != ReportCardMode.ALL) {
            Spacer(Modifier.height(Spacing.s))
            if (options.isEmpty()) {
                Text(
                    "Периоды ещё не загружены",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.screen),
                )
            } else {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.screen),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    options.forEachIndexed { index, option ->
                        val selected = if (mode == ReportCardMode.QUARTER) {
                            index == qIndex
                        } else {
                            index == sIndex
                        }
                        BouncyFilterChip(
                            selected = selected,
                            border = null,
                            onClick = {
                                if (mode == ReportCardMode.QUARTER) {
                                    quarterIndex = index
                                } else {
                                    semesterIndex = index
                                }
                            },
                            colors = generatorChipColors(),
                            label = {
                                Text(
                                    option.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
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
                    border = null,
                    onClick = { aspectOrdinal = item.ordinal },
                    colors = generatorChipColors(),
                    label = {
                        Text(
                            item.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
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
                    border = null,
                    onClick = { styleOrdinal = item.ordinal },
                    colors = generatorChipColors(),
                    label = {
                        Text(
                            item.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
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
            GeneratorToggleRow(
                title = "Антиповтор",
                subtitle = "Скрывает похожие названия: «Иностранный язык (немецкий язык)» и «Иностранный язык (немецкий)»",
                checked = antiRepeat,
                onChange = { antiRepeat = it },
            )
            GeneratorToggleRow(
                title = "Показывать предметы без оценок",
                subtitle = "Например, внеурочная деятельность — по умолчанию скрыта",
                checked = showEmptySubjects,
                onChange = { showEmptySubjects = it },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { subjectsExpanded = !subjectsExpanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Показывать в табеле",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Выбрано $selectedCount из ${allKeys.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    if (subjectsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (subjectsExpanded) "Свернуть список" else "Развернуть список",
                )
            }
            if (subjectsExpanded) {
                if (visibleSources.isEmpty()) {
                    Text(
                        "Оценок пока нет — список предметов появится после синхронизации.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        TextButton(onClick = { updateSelection(allKeys) }) {
                            Text("Выбрать все")
                        }
                        TextButton(onClick = { updateSelection(emptySet()) }) {
                            Text("Снять все")
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        visibleSources.forEach { source ->
                            val key = ReportCardBuilder.normalizeSubjectKey(source.name)
                            val checked = key in visibleKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { toggleSubject(key) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { toggleSubject(key) },
                                )
                                Text(
                                    source.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Экспорт.
        Spacer(Modifier.height(Spacing.xl))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            PillButton(
                onClick = { export(share = false) },
                enabled = !exporting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.s))
                Text("Сохранить в галерею", maxLines = 1)
            }
            PillButton(
                onClick = { export(share = true) },
                enabled = !exporting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.s))
                Text("Поделиться", maxLines = 1)
            }
            val status = message
            if (status != null) {
                Text(
                    status,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        }
        Spacer(Modifier.height(if (embedded) Spacing.l else Spacing.xxl + 64.dp))
    }
}

@Composable
private fun GeneratorToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(Spacing.m))
        BouncySwitch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun generatorChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
)

/** Сохраняет PNG в «Галерею» (Android 10+): Pictures/Orbita без лишних разрешений. */
private suspend fun saveToGallery(context: Context, bitmap: Bitmap): Boolean =
    withContext(Dispatchers.IO) {
        val name = "tabel-${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Orbita")
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            val written = runCatching {
                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                } ?: false
            }.getOrDefault(false)
            if (!written) {
                runCatching { resolver.delete(uri, null, null) }
                false
            } else {
                true
            }
        } else {
            // Android 8–9: без разрешения на запись сохраняем в каталог приложения.
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "orbita")
            dir.mkdirs()
            val file = File(dir, name)
            file.outputStream().use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) }
            true
        }
    }

/** Пишет PNG в кэш и отдаёт Uri через FileProvider для «Поделиться». */
private fun saveForShare(context: Context, bitmap: Bitmap): Uri {
    val dir = File(context.cacheDir, "reports")
    dir.mkdirs()
    val file = File(dir, "tabel-share-${System.currentTimeMillis()}.png")
    file.outputStream().use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) }
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

private fun shareReportImage(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Поделиться табелем"))
}
