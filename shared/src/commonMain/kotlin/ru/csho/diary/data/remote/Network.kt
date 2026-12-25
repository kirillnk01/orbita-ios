package ru.csho.diary.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import ru.csho.diary.core.AppConfig
import ru.csho.diary.data.remote.dto.ApiEnvelope
import ru.csho.diary.data.remote.dto.BellDto
import ru.csho.diary.data.remote.dto.LessonDto
import ru.csho.diary.data.remote.dto.LoginDto
import ru.csho.diary.data.remote.dto.PeriodDto
import ru.csho.diary.data.remote.dto.SubjectMarksDto
import ru.csho.diary.data.remote.dto.SubjectTotalsDto
import ru.csho.diary.data.remote.dto.TimetableDayDto
import ru.csho.diary.domain.model.Account
import ru.orbita.shared.platform.createPlatformHttpClient

/** Сервер дневника ответил ошибкой (перегрузка, ошибка БД/PHP или HTML вместо JSON). */
class DiaryServerException(message: String) : Exception(message)

object ServerFailureDetector {
    private val markers = listOf(
        "PostgreSQL",
        "No PostgreSQL link",
        "SQLSTATE",
        "pg_connect",
        "PDOException",
        "Fatal error",
        "Uncaught Error",
        "Twig",
        "Unexpected operator",
        "Произошла ошибка при обработке запроса",
        "Stack trace",
    )

    fun findMarker(body: String): String? =
        markers.firstOrNull { body.contains(it, ignoreCase = true) }

    fun looksLikeHtml(body: String): Boolean {
        val trimmed = body.trimStart()
        if (trimmed.startsWith("<")) return true
        val lower = trimmed.lowercase()
        return lower.startsWith("<!doctype html") || lower.startsWith("<html")
    }

    fun isServerFailure(code: Int, body: String): Boolean {
        if (code == 401 || code == 403) return findMarker(body) != null
        if (code in setOf(500, 502, 503, 504)) return true
        if (findMarker(body) != null) return true
        return looksLikeHtml(body)
    }
}

object AppJson {
    val instance: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }
}

object AccountHolder {
    var account: Account? = null
}

interface DiaryApi {
    suspend fun login(body: JsonObject): ApiEnvelope<LoginDto>
    suspend fun diaryDay(body: JsonObject): ApiEnvelope<List<LessonDto>>
    suspend fun teacherScheduleDay(body: JsonObject): ApiEnvelope<List<TimetableDayDto>>
    suspend fun allPeriods(body: JsonObject): ApiEnvelope<List<PeriodDto>>
    suspend fun marksByPeriod(body: JsonObject): ApiEnvelope<List<SubjectMarksDto>>
    suspend fun marksByPeriodRaw(body: JsonObject): JsonElement
    suspend fun periodMarks(body: JsonObject): ApiEnvelope<List<SubjectTotalsDto>>
    suspend fun lessonTimes(body: JsonObject): ApiEnvelope<List<BellDto>>
    suspend fun averageMarks(body: JsonObject): ApiEnvelope<JsonObject>
    suspend fun absence(body: JsonObject): ApiEnvelope<JsonObject>
    suspend fun version(body: JsonObject): JsonObject
}

class NetworkFactory {
    var refreshHook: (() -> Boolean)? = null

    private val client: HttpClient = createPlatformHttpClient {
        install(ContentNegotiation) { json(AppJson.instance) }
        install(HttpTimeout) {
            requestTimeoutMillis = AppConfig.READ_TIMEOUT_MS + 4000L
            connectTimeoutMillis = AppConfig.CONNECT_TIMEOUT_MS
            socketTimeoutMillis = AppConfig.READ_TIMEOUT_MS
        }
    }

    private suspend fun rawPost(path: String, body: JsonObject): JsonElement {
        var attempt = 0
        var refreshed = false
        while (true) {
            try {
                val response = client.post(AppConfig.BASE_URL + path) {
                    contentType(ContentType.Application.Json)
                    header(HttpHeaders.UserAgent, AppConfig.USER_AGENT)
                    header(HttpHeaders.Accept, "application/json")
                    header("X-Client", "CshoDiary")
                    AccountHolder.account?.let { current ->
                        if (current.apikey.isNotBlank()) {
                            header("X-Api-Key", current.apikey)
                            header(HttpHeaders.Authorization, "Bearer ${current.apikey}")
                        }
                        if (current.guid.isNotBlank()) header("X-Participant", current.guid)
                        if (current.sessionId.isNotBlank()) header("X-Session-Id", current.sessionId)
                    }
                    setBody(body)
                }
                val status = response.status.value
                val text = response.bodyAsText()
                if (status in 500..599 && attempt < AppConfig.MAX_RETRIES) {
                    attempt++
                    delay(250L * attempt)
                    continue
                }
                if ((status == 401 || status == 403) && !refreshed) {
                    refreshed = true
                    if (refreshHook?.invoke() == true) continue
                }
                if (ServerFailureDetector.isServerFailure(status, text)) {
                    if (attempt < AppConfig.MAX_RETRIES) {
                        attempt++
                        delay(250L * attempt)
                        continue
                    }
                    val marker = ServerFailureDetector.findMarker(text)
                    val reason = marker ?: if (ServerFailureDetector.looksLikeHtml(text)) {
                        "HTML вместо JSON"
                    } else {
                        "HTTP $status"
                    }
                    throw DiaryServerException("Сервер дневника: $reason")
                }
                return AppJson.instance.parseToJsonElement(text)
            } catch (error: DiaryServerException) {
                throw error
            } catch (error: Exception) {
                if (attempt < AppConfig.MAX_RETRIES) {
                    attempt++
                    delay(250L * attempt)
                    continue
                }
                throw error
            }
        }
    }

    private suspend inline fun <reified T> post(path: String, body: JsonObject): T {
        val raw = rawPost(path, body)
        return AppJson.instance.decodeFromString<T>(raw.toString())
    }

    private val apiImpl: DiaryApi = object : DiaryApi {
        override suspend fun login(body: JsonObject): ApiEnvelope<LoginDto> =
            post("journals/login", body)

        override suspend fun diaryDay(body: JsonObject): ApiEnvelope<List<LessonDto>> =
            post("journals/diaryday", body)

        override suspend fun teacherScheduleDay(body: JsonObject): ApiEnvelope<List<TimetableDayDto>> =
            post("journals/teacher-schedule-day", body)

        override suspend fun allPeriods(body: JsonObject): ApiEnvelope<List<PeriodDto>> =
            post("journals/allperiods", body)

        override suspend fun marksByPeriod(body: JsonObject): ApiEnvelope<List<SubjectMarksDto>> =
            post("journals/marksbyperiod", body)

        override suspend fun marksByPeriodRaw(body: JsonObject): JsonElement =
            rawPost("journals/marksbyperiod", body)

        override suspend fun periodMarks(body: JsonObject): ApiEnvelope<List<SubjectTotalsDto>> =
            post("journals/periodmarks", body)

        override suspend fun lessonTimes(body: JsonObject): ApiEnvelope<List<BellDto>> =
            post("journals/get-lesson-times", body)

        override suspend fun averageMarks(body: JsonObject): ApiEnvelope<JsonObject> =
            post("journals/averagemarks", body)

        override suspend fun absence(body: JsonObject): ApiEnvelope<JsonObject> =
            post("journals/get-absence", body)

        override suspend fun version(body: JsonObject): JsonObject =
            rawPost("settings/version", body).jsonObject
    }

    val api: DiaryApi get() = apiImpl

    fun emptyBody(): JsonObject = JsonObject(emptyMap())

    fun body(vararg pairs: Pair<String, String>): JsonObject =
        JsonObject(pairs.associate { (key, value) -> key to JsonPrimitive(value) })
}

fun maskSensitiveData(source: String): String {
    if (source.length < 24) return source
    return source
        .replace(Regex("(?i)(\"(?:apikey|api_key|sid|session_id|password)\"\\s*:\\s*\")[^\"]+(\")"), "$1***$2")
        .replace(Regex("(?i)(\"(?:guid|sys_guid)\"\\s*:\\s*\")[^\"]+(\")"), "$1***$2")
}
