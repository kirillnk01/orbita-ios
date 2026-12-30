package ru.csho.diary.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.csho.diary.domain.model.Lesson
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Search

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailSheet(
    lesson: Lesson,
    onDismiss: () -> Unit,
    onSaveNote: (String, String) -> Unit,
    nextHomework: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    fun openTopicSearch() {
        val query = Uri.encode("${lesson.subject} ${lesson.topic}".trim())
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query")),
            )
        }
    }
    var note by remember(lesson.id) { mutableStateOf(lesson.homeworkNote) }
    var photo by remember(lesson.id) { mutableStateOf(lesson.homeworkPhoto) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.subject, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(
                            lesson.timeRange.takeIf { it.isNotBlank() },
                            lesson.teacher.takeIf { it.isNotBlank() },
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val markNumbers = lesson.markNumbers
                if (markNumbers.isNotEmpty()) {
                    GradePill(
                        value = markNumbers.min(),
                        label = markNumbers.joinToString("/"),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            if (lesson.topic.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = { openTopicSearch() }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Тема урока", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(lesson.topic, style = MaterialTheme.typography.bodyLarge)
                    }
                    androidx.compose.material3.Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Найти в Google",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(18.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            if (lesson.previousHomework.isNotBlank()) {
                HomeworkSection(
                    "Домашнее задание на сегодня",
                    lesson.previousHomework,
                    bold = true,
                    maxLines = Int.MAX_VALUE,
                )
                Spacer(Modifier.height(12.dp))
            }
            // `HOMEWORK` урока — задание к следующему уроку. Фолбэк —
            // `HOMEWORK_PREVIOUS` следующего урока того же предмета.
            val next = lesson.homework.trim()
                .ifEmpty { nextHomework?.trim().orEmpty() }
            if (next.isNotBlank()) {
                Text(
                    "Домашнее задание на следующий урок",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(next, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
            } else {
                HomeworkSection(
                    "Домашнее задание на следующий урок",
                    "Пока ничего не задано",
                    muted = true,
                    maxLines = Int.MAX_VALUE,
                )
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Заметка к уроку",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Что уточнить, что принести…") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(20.dp),
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onSaveNote(note, photo)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Сохранить заметку")
            }
            if (lesson.controlWork) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.width(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Похоже на контрольную или самостоятельную работу",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

