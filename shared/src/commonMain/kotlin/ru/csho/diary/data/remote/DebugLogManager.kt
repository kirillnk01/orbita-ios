package ru.csho.diary.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class DebugLogEntry(
    val id: Long,
    val timestamp: Long,
    val tag: String,
    val message: String,
) {
    fun asText(): String = buildString {
        val dt = kotlinx.datetime.Instant.fromEpochMilliseconds(timestamp)
            .toLocalDateTime(TimeZone.currentSystemDefault())
        val time = "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}:" +
            dt.second.toString().padStart(2, '0')
        appendLine("[$time] $tag")
        appendLine(message)
    }
}

object DebugLogManager {
    private const val LIMIT = 300
    private var counter = 1L
    private val _events = MutableStateFlow<List<DebugLogEntry>>(emptyList())
    val events = _events.asStateFlow()

    fun log(tag: String, message: String) {
        if (message.isBlank()) return
        val entry = DebugLogEntry(
            id = counter++,
            timestamp = Clock.System.now().toEpochMilliseconds(),
            tag = tag,
            message = message,
        )
        _events.value = (listOf(entry) + _events.value).take(LIMIT)
    }

    fun clear() {
        _events.value = emptyList()
    }

    /** Удаляет диагностические записи старше 7 дней. */
    fun pruneOlderThan(maxAgeMillis: Long = 7L * 24 * 60 * 60 * 1000L) {
        val threshold = Clock.System.now().toEpochMilliseconds() - maxAgeMillis
        val filtered = _events.value.filter { it.timestamp >= threshold }
        if (filtered.size != _events.value.size) _events.value = filtered
    }

    /** Автоочистка старых диагностических логов при старте. */
    fun cleanupOldLogs() {
        pruneOlderThan()
    }

    fun logGradesFilter(
        periodLabel: String,
        from: String,
        to: String,
        received: Int,
        kept: Int,
        dropped: List<String>,
        unparsed: List<String>,
    ) {
        val title = if (periodLabel.isBlank()) "весь год" else periodLabel
        val text = buildString {
            appendLine("Период: $title ($from..$to)")
            appendLine("До фильтра: $received, после: $kept, отсеяно: ${dropped.size}")
            if (dropped.isNotEmpty()) {
                appendLine("Отсеяно:")
                dropped.take(40).forEach { appendLine("  $it") }
                if (dropped.size > 40) appendLine("  ... и ещё ${dropped.size - 40}")
            }
            if (unparsed.isNotEmpty()) {
                appendLine("Нераспознанные даты (оставлены в периоде):")
                unparsed.take(40).forEach { appendLine("  $it") }
            }
        }
        log("Оценки/фильтр", text.trimEnd())
    }

    fun asText(): String = _events.value.joinToString(separator = "\n\n") { it.asText() }
}
