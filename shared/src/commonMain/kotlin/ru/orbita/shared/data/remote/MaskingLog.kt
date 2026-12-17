package ru.orbita.shared.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NetworkLogEntry(
    val id: Long,
    val timestamp: Long,
    val method: String,
    val url: String,
    val requestBody: String,
    val responseBody: String,
    val status: Int,
    val durationMs: Long,
)

object NetworkLogStore {
    private const val MAX_ENTRIES = 80
    private var seq = 0L
    private val _entries = MutableStateFlow<List<NetworkLogEntry>>(emptyList())
    val entries: StateFlow<List<NetworkLogEntry>> = _entries.asStateFlow()

    fun record(entry: NetworkLogEntry) {
        _entries.value = (_entries.value + entry).takeLast(MAX_ENTRIES)
    }

    fun clear() {
        _entries.value = emptyList()
    }

    fun mask(text: String): String {
        if (text.isBlank()) return text
        var result = text
        result = Regex(
            """(?i)("?(?:apikey|api_key|sid|session_id|sessionId|password|pass|token|guid|authorization|X-Api-Key)"?\s*[:=]\s*")([^"]+)(")""",
        ).replace(result) { m -> m.groupValues[1] + "***" + m.groupValues[3] }
        result = Regex(
            """(?i)\b(apikey|api_key|sid|session_id|sessionId|password|token|guid)\s*=\s*([^&\s;,}]+)""",
        ).replace(result) { m -> m.groupValues[1] + "=***" }
        result = Regex("""(?i)Bearer\s+[A-Za-z0-9._\-]+""").replace(result, "Bearer ***")
        return result
    }
}

class MaskedNetworkLogger {
    private var counter = 0L
    fun log(
        method: String,
        url: String,
        requestBody: String,
        responseBody: String,
        status: Int,
        durationMs: Long,
    ) {
        NetworkLogStore.record(
            NetworkLogEntry(
                id = ++counter,
                timestamp = kotlin.time.TimeSource.Monotonic.markNow().toString().hashCode().toLong(),
                method = method,
                url = NetworkLogStore.mask(url),
                requestBody = NetworkLogStore.mask(requestBody),
                responseBody = NetworkLogStore.mask(responseBody).take(8000),
                status = status,
                durationMs = durationMs,
            ),
        )
    }
}
