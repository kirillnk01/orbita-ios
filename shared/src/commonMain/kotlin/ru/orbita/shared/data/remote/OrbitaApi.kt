package ru.orbita.shared.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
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
import ru.orbita.shared.core.AppConfig
import ru.orbita.shared.platform.createPlatformHttpClient
import ru.orbita.shared.data.remote.dto.ApiEnvelope
import ru.orbita.shared.data.remote.dto.BellDto
import ru.orbita.shared.data.remote.dto.LessonDto
import ru.orbita.shared.data.remote.dto.LoginDto
import ru.orbita.shared.data.remote.dto.PeriodDto
import ru.orbita.shared.data.remote.dto.SubjectMarksDto
import ru.orbita.shared.data.remote.dto.SubjectTotalsDto
import ru.orbita.shared.domain.model.Account
import kotlin.time.TimeSource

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


class OrbitaApi {
    var accountProvider: () -> Account? = { AccountHolder.account }
    var refreshHook: (suspend () -> Boolean)? = null

    private val logger = MaskedNetworkLogger()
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
            val started = TimeSource.Monotonic.markNow()
            try {
                val response = client.post(AppConfig.BASE_URL + path) {
                    contentType(ContentType.Application.Json)
                    header(HttpHeaders.UserAgent, AppConfig.USER_AGENT)
                    header(HttpHeaders.Accept, "application/json")
                    header("X-Client", "Orbita")
                    accountProvider()?.let { current ->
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
                logger.log("POST", path, body.toString(), text, status, started.elapsedNow().inWholeMilliseconds)
                if (status in 500..599 && attempt < AppConfig.MAX_RETRIES) {
                    attempt++
                    delay(250L * attempt)
                    continue
                }
                if ((status == 401 || status == 403) && !refreshed) {
                    refreshed = true
                    if (refreshHook?.invoke() == true) continue
                }
                return AppJson.instance.parseToJsonElement(text)
            } catch (error: Exception) {
                logger.log(
                    "POST", path, body.toString(), "ERROR: ${error.message}",
                    0, started.elapsedNow().inWholeMilliseconds,
                )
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

    suspend fun login(body: JsonObject): ApiEnvelope<LoginDto> =
        post("journals/login", body)

    suspend fun diaryDay(body: JsonObject): ApiEnvelope<List<LessonDto>> =
        post("journals/diaryday", body)

    suspend fun teacherScheduleDay(body: JsonObject): ApiEnvelope<List<JsonObject>> =
        post("journals/teacher-schedule-day", body)

    suspend fun allPeriods(body: JsonObject): ApiEnvelope<List<PeriodDto>> =
        post("journals/allperiods", body)

    suspend fun marksByPeriodRaw(body: JsonObject): JsonElement =
        rawPost("journals/marksbyperiod", body)

    suspend fun marksByPeriod(body: JsonObject): List<SubjectMarksDto> =
        MarksParser.parseMarksResponse(marksByPeriodRaw(body)).orEmpty()

    suspend fun periodMarks(body: JsonObject): ApiEnvelope<List<SubjectTotalsDto>> =
        post("journals/periodmarks", body)

    suspend fun lessonTimes(body: JsonObject): ApiEnvelope<List<BellDto>> =
        post("journals/get-lesson-times", body)

    suspend fun averageMarks(body: JsonObject): ApiEnvelope<JsonObject> =
        post("journals/averagemarks", body)

    suspend fun absence(body: JsonObject): ApiEnvelope<JsonObject> =
        post("journals/get-absence", body)

    suspend fun version(body: JsonObject): JsonObject = rawPost("settings/version", body).jsonObject

    fun emptyBody(): JsonObject = JsonObject(emptyMap())

    fun body(vararg pairs: Pair<String, String>): JsonObject =
        JsonObject(pairs.associate { (key, value) -> key to JsonPrimitive(value) })
}

fun orbitaBody(vararg pairs: Pair<String, String>): JsonObject =
    JsonObject(pairs.associate { (key, value) -> key to JsonPrimitive(value) })
