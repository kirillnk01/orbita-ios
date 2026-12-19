package ru.csho.diary.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock

data class NetworkLog(
    val id: Long,
    val timestamp: Long,
    val method: String,
    val url: String,
    val requestBody: String,
    val responseCode: Int,
    val responseBody: String,
    val durationMs: Long,
) {
    val ok: Boolean get() = responseCode in 200..299

    fun asText(): String = buildString {
        appendLine("$method $url")
        appendLine("Время: $timestamp, статус: ${if (responseCode == 0) "ERR" else responseCode}, ${durationMs} мс")
        appendLine("Запрос:")
        appendLine(requestBody.ifBlank { "<пусто>" })
        appendLine("Ответ:")
        appendLine(responseBody.ifBlank { "<пусто>" })
    }
}

object NetworkLogStore {
    private const val LIMIT = 80
    private var counter = 1L
    private val _logs = MutableStateFlow<List<NetworkLog>>(emptyList())
    val logs = _logs.asStateFlow()

    fun record(
        method: String,
        url: String,
        requestBody: String,
        responseCode: Int,
        responseBody: String,
        durationMs: Long,
    ) {
        val entry = NetworkLog(
            id = counter++,
            timestamp = Clock.System.now().toEpochMilliseconds(),
            method = method,
            url = maskSensitiveData(url),
            requestBody = maskSensitiveData(requestBody),
            responseCode = responseCode,
            responseBody = maskSensitiveData(responseBody),
            durationMs = durationMs,
        )
        _logs.value = (listOf(entry) + _logs.value).take(LIMIT)
    }

    fun clear() {
        _logs.value = emptyList()
    }

    fun asText(): String = _logs.value.joinToString(separator = "\n\n") { it.asText() }
}
