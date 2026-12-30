package ru.csho.diary.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import ru.csho.diary.core.AppConfig
import ru.csho.diary.domain.model.Account
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Клиент облачного моста «Орбита Web»: подтверждение входа в веб-версию по QR. */
object WebBridgeClient {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(AppConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(AppConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(AppConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private fun accountJson(account: Account): JsonObject = buildJsonObject {
        put("guid", account.guid)
        put("name", account.name)
        put("grade", account.grade)
        put("school", account.school)
        put("schoolGuid", account.schoolGuid)
        put("schoolId", account.schoolId)
        put("role", account.role.name.lowercase())
        put("apikey", account.apikey)
        put("sid", account.sid)
        put("sessionId", account.sessionId)
    }

    /**
     * POST `<WEB_BRIDGE_URL>?action=qr_confirm` с токеном и актуальной сессией
     * активного пользователя (cookies/apikey и все его профили).
     */
    suspend fun confirmLogin(
        token: String,
        active: Account,
        profiles: List<Account>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val sessionId = active.sessionId.ifBlank { active.sid }.ifBlank { "orbita-${active.guid}" }
            val payload = buildJsonObject {
                put("token", token)
                put(
                    "session",
                    buildJsonObject {
                        put("id", sessionId)
                        put("sessionId", active.sessionId)
                        put("sid", active.sid)
                        put("token", token)
                        put("apikey", active.apikey)
                        put("guid", active.guid)
                        put("userGuid", active.guid)
                        put("createdAt", System.currentTimeMillis())
                    },
                )
                putJsonArray("accounts") {
                    profiles.forEach { addJsonObject { accountJson(it) } }
                }
                put("account", accountJson(active))
            }
            val base = AppConfig.WEB_BRIDGE_URL
            val separator = if (base.contains('?')) "&" else "?"
            val request = Request.Builder()
                .url("$base${separator}action=qr_confirm")
                .header("Accept", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("Сервер моста ответил ошибкой ${response.code}")
                }
                val parsed = runCatching { AppJson.instance.parseToJsonElement(body).jsonObject }.getOrNull()
                if (parsed != null) {
                    val ok = parsed["ok"]?.let { runCatching { it.jsonPrimitive.booleanOrNull }.getOrNull() }
                    val success = parsed["success"]?.let { runCatching { it.jsonPrimitive.booleanOrNull }.getOrNull() }
                    if (ok == false || success == false) {
                        val message = listOf("error", "message")
                            .firstNotNullOfOrNull { key ->
                                parsed[key]?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }
                            }
                            ?.takeIf { it.isNotBlank() }
                        throw IOException(message ?: "Не удалось подтвердить вход на ПК")
                    }
                }
            }
        }
    }
}
