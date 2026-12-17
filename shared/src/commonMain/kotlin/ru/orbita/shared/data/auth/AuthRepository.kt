package ru.orbita.shared.data.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import ru.orbita.shared.core.AppConfig
import ru.orbita.shared.core.DateTools
import ru.orbita.shared.core.DemoConfig
import ru.orbita.shared.data.remote.AccountHolder
import ru.orbita.shared.data.remote.AppJson
import ru.orbita.shared.data.remote.OrbitaApi
import ru.orbita.shared.data.remote.dto.LoginDto
import ru.orbita.shared.data.remote.orbitaBody
import ru.orbita.shared.data.secure.SecureKeys
import ru.orbita.shared.data.secure.SecureStorage
import ru.orbita.shared.data.secure.createSecureStorage
import ru.orbita.shared.domain.model.Account
import ru.orbita.shared.domain.model.LoginOutcome
import ru.orbita.shared.domain.model.Role

@Serializable
private data class StoredAccount(
    val guid: String,
    val apikey: String,
    val name: String = "Ученик",
    val grade: String = "",
    val school: String = "",
    val schoolGuid: String = "",
    val schoolId: String = "",
    val role: String = "STUDENT",
    val sex: String = "",
    val sid: String = "",
    val sessionId: String = "",
    val active: Boolean = false,
    val addedAt: Long = 0L,
)

class AuthRepository(
    private val api: OrbitaApi,
    private val storage: SecureStorage = createSecureStorage(),
) {
    private val refreshMutex = Mutex()
    private var lastRefreshAt = 0L
    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _activeAccount = MutableStateFlow<Account?>(null)
    val activeAccount: StateFlow<Account?> = _activeAccount.asStateFlow()

    init {
        api.accountProvider = { _activeAccount.value }
        load()
    }

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private fun load() {
        val raw = storage.get(SecureKeys.ACCOUNTS).orEmpty()
        if (raw.isBlank()) return
        val stored = runCatching {
            AppJson.instance.decodeFromString<List<StoredAccount>>(raw)
        }.getOrDefault(emptyList())
        val loaded = stored.map { it.toAccount() }
        _accounts.value = loaded
        val active = loaded.firstOrNull { it.active }
        _activeAccount.value = active
        AccountHolder.account = active
    }

    private fun save(accounts: List<Account>) {
        _accounts.value = accounts
        val stored = accounts.map { StoredAccount(
            guid = it.guid,
            apikey = it.apikey,
            name = it.name,
            grade = it.grade,
            school = it.school,
            schoolGuid = it.schoolGuid,
            schoolId = it.schoolId,
            role = it.role.name,
            sex = it.sex,
            sid = it.sid,
            sessionId = it.sessionId,
            active = it.active,
            addedAt = it.addedAt,
        ) }
        storage.put(SecureKeys.ACCOUNTS, AppJson.instance.encodeToString(stored))
        val active = accounts.firstOrNull { it.active }
        _activeAccount.value = active
        AccountHolder.account = active
    }

    suspend fun loginWithSid(sid: String): LoginOutcome {
        if (sid.isBlank()) return LoginOutcome(null, "Пустой идентификатор сессии")
        return try {
            val response = api.login(
                orbitaBody(
                    "apikey" to AppConfig.PUBLIC_API_KEY,
                    "sid" to sid.trim(),
                ),
            )
            if (!response.success || response.data == null) {
                LoginOutcome(null, response.message.ifBlank { "Сервер отклонил сессию Госуслуг" })
            } else {
                val accounts = accountsFromLogin(response.data!!, sid)
                if (accounts.isEmpty()) {
                    LoginOutcome(null, response.message.ifBlank { "В профиле нет привязанных участников" })
                } else {
                    persist(accounts, accounts.first().guid)
                    LoginOutcome(accounts.first())
                }
            }
        } catch (error: Exception) {
            LoginOutcome(null, error.friendlyMessage())
        }
    }

    suspend fun loginWithPassword(
        login: String,
        password: String,
        apikey: String = AppConfig.PUBLIC_API_KEY,
    ): LoginOutcome {
        if (login.isBlank() || password.isBlank()) return LoginOutcome(null, "Введите логин и пароль")
        return try {
            val response = api.login(
                orbitaBody(
                    "apikey" to apikey.trim().ifBlank { AppConfig.PUBLIC_API_KEY },
                    "login" to login.trim(),
                    "password" to password,
                ),
            )
            if (!response.success || response.data == null) {
                LoginOutcome(null, response.message.ifBlank { "Неверный логин или пароль" })
            } else {
                val accounts = accountsFromLogin(response.data!!, sid = "")
                if (accounts.isEmpty()) {
                    LoginOutcome(null, response.message.ifBlank { "В профиле нет привязанных участников" })
                } else {
                    persist(accounts, accounts.first().guid)
                    LoginOutcome(accounts.first())
                }
            }
        } catch (error: Exception) {
            LoginOutcome(null, error.friendlyMessage())
        }
    }

    suspend fun loginManually(
        input: String,
        login: String = "",
        password: String = "",
    ): LoginOutcome {
        val raw = input.trim()
        if (raw.isBlank()) {
            if (login.isNotBlank() && password.isNotBlank()) return loginWithPassword(login, password)
            return LoginOutcome(null, "Вставьте токен, guid или JSON")
        }
        if (raw.startsWith("{")) {
            val parsed = runCatching { AppJson.instance.parseToJsonElement(raw).jsonObject }.getOrNull()
                ?: return LoginOutcome(null, "Некорректный JSON")
            val sid = parsed["sid"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            if (!sid.isNullOrBlank()) return loginWithSid(sid)
            val guid = parsed["guid"]?.jsonPrimitive?.content
                ?: parsed["SYS_GUID"]?.jsonPrimitive?.content
                ?: parsed["user_sys_guid"]?.jsonPrimitive?.content
                ?: return LoginOutcome(null, "В JSON нет поля guid")
            val apikey = parsed["apikey"]?.jsonPrimitive?.content
                ?: parsed["api_key"]?.jsonPrimitive?.content
                ?: AppConfig.PUBLIC_API_KEY
            val name = parsed["name"]?.jsonPrimitive?.content
                ?: parsed["user_name"]?.jsonPrimitive?.content
                ?: "Ученик"
            return saveManual(guid, apikey, name)
        }

        val sid = Regex("""sid\s*[=:]\s*([^\s;,]+)""", RegexOption.IGNORE_CASE).find(raw)
        if (sid != null) return loginWithSid(sid.groupValues[1])

        val guidAssign = Regex("""guid\s*[=:]\s*([^\s;,]+)""", RegexOption.IGNORE_CASE).find(raw)
        val apikeyAssign = Regex("""api_?key\s*[=:]\s*([^\s;,]+)""", RegexOption.IGNORE_CASE).find(raw)
        if (guidAssign != null) {
            return saveManual(
                guid = guidAssign.groupValues[1],
                apikey = apikeyAssign?.groupValues?.getOrNull(1) ?: AppConfig.PUBLIC_API_KEY,
                name = "Ученик",
            )
        }

        val tokens = raw.split('|', ' ', '\n', '\t', ';').map { it.trim() }.filter { it.isNotBlank() }
        val guid = tokens.firstOrNull() ?: return LoginOutcome(null, "Не удалось распознать guid")
        if (guid.length < 6) return LoginOutcome(null, "guid слишком короткий")
        val apikey = tokens.getOrNull(1) ?: AppConfig.PUBLIC_API_KEY
        return saveManual(guid, apikey, "Ученик")
    }

    private suspend fun saveManual(guid: String, apikey: String, name: String): LoginOutcome {
        val warning = try {
            val response = api.diaryDay(
                orbitaBody(
                    "apikey" to apikey,
                    "guid" to guid,
                    "date" to DateTools.todayString(),
                ),
            )
            if (!response.success) {
                "Сервер ответил: ${response.message.ifBlank { "нет данных" }}. Токен сохранён."
            } else null
        } catch (_: Exception) {
            "Сервер недоступен. Токен сохранён, данные подтянутся позже."
        }
        val account = Account(
            guid = guid,
            apikey = apikey,
            name = name,
            role = Role.STUDENT,
            active = true,
            addedAt = now(),
        )
        persist(listOf(account), account.guid)
        return LoginOutcome(account, warning)
    }

    private fun accountsFromLogin(data: LoginDto, sid: String): List<Account> {
        val result = mutableListOf<Account>()
        val seen = mutableSetOf<String>()
        data.schools.forEach { school ->
            val schoolInfo = school.school
            school.participant?.let { participant ->
                if (participant.sysGuid.isNotBlank() && seen.add(participant.sysGuid)) {
                    result += Account(
                        guid = participant.sysGuid,
                        apikey = AppConfig.PUBLIC_API_KEY,
                        name = participant.fullName.ifBlank { data.fullName },
                        grade = participant.grade?.name.orEmpty(),
                        school = schoolInfo?.shortName?.ifBlank { schoolInfo.name }
                            ?: participant.grade?.school?.shortName?.ifBlank { participant.grade?.school?.name.orEmpty() }
                            ?: "",
                        schoolGuid = schoolInfo?.sysGuid ?: participant.grade?.school?.sysGuid.orEmpty(),
                        schoolId = schoolInfo?.id?.toString()
                            ?: participant.grade?.school?.id?.toString().orEmpty(),
                        role = Role.STUDENT,
                        sex = participant.sex,
                        sid = sid,
                        sessionId = data.sessionId,
                        active = result.isEmpty(),
                        addedAt = now(),
                    )
                }
            }
            school.teacher?.let { teacher ->
                if (teacher.sysGuid.isNotBlank() && seen.add(teacher.sysGuid)) {
                    val full = listOf(teacher.surname, teacher.name, teacher.secondName)
                        .filter { it.isNotBlank() && it != "null" }.joinToString(" ")
                    result += Account(
                        guid = teacher.sysGuid,
                        apikey = AppConfig.PUBLIC_API_KEY,
                        name = full.ifBlank { data.fullName },
                        school = schoolInfo?.shortName?.ifBlank { schoolInfo.name }.orEmpty(),
                        schoolGuid = schoolInfo?.sysGuid.orEmpty(),
                        schoolId = schoolInfo?.id?.toString().orEmpty(),
                        role = Role.TEACHER,
                        sex = teacher.sex,
                        sid = sid,
                        sessionId = data.sessionId,
                        active = result.isEmpty(),
                        addedAt = now(),
                    )
                }
            }
            school.userParticipants.forEach { participant ->
                if (participant.sysGuid.isNotBlank() && seen.add(participant.sysGuid)) {
                    // USER_PARTICIPANTS: дети родителя становятся отдельными профилями.
                    result += Account(
                        guid = participant.sysGuid,
                        apikey = AppConfig.PUBLIC_API_KEY,
                        name = participant.fullName.ifBlank { data.fullName },
                        grade = participant.grade?.name.orEmpty(),
                        school = schoolInfo?.shortName?.ifBlank { schoolInfo.name }
                            ?: participant.grade?.school?.shortName?.ifBlank { participant.grade?.school?.name.orEmpty() }
                            ?: "",
                        schoolGuid = schoolInfo?.sysGuid ?: participant.grade?.school?.sysGuid.orEmpty(),
                        schoolId = schoolInfo?.id?.toString()
                            ?: participant.grade?.school?.id?.toString().orEmpty(),
                        role = Role.STUDENT,
                        sex = participant.sex,
                        sid = sid,
                        sessionId = data.sessionId,
                        active = result.isEmpty(),
                        addedAt = now(),
                    )
                }
            }
            school.parent?.let { parent ->
                if (parent.sysGuid.isNotBlank() && seen.add(parent.sysGuid) && result.isEmpty()) {
                    val full = listOf(parent.surname, parent.name, parent.secondName)
                        .filter { it.isNotBlank() && it != "null" }.joinToString(" ")
                    result += Account(
                        guid = parent.sysGuid,
                        apikey = AppConfig.PUBLIC_API_KEY,
                        name = full.ifBlank { data.fullName },
                        school = schoolInfo?.shortName?.ifBlank { schoolInfo.name }.orEmpty(),
                        schoolGuid = schoolInfo?.sysGuid.orEmpty(),
                        schoolId = schoolInfo?.id?.toString().orEmpty(),
                        role = Role.PARENT,
                        sex = parent.sex,
                        sid = sid,
                        sessionId = data.sessionId,
                        active = true,
                        addedAt = now(),
                    )
                }
            }
        }
        return result
    }

    private fun persist(accounts: List<Account>, activeGuid: String) {
        val normalized = accounts.map { it.copy(active = it.guid == activeGuid) }
        save(normalized)
        lastRefreshAt = now()
    }

    fun startDemo(): Account {
        val demo = Account(
            guid = DemoConfig.GUID,
            apikey = DemoConfig.APIKEY,
            name = DemoConfig.NAME,
            grade = DemoConfig.GRADE,
            school = DemoConfig.SCHOOL,
            schoolGuid = DemoConfig.SCHOOL_GUID,
            role = Role.STUDENT,
            sid = DemoConfig.SID,
            sessionId = DemoConfig.SESSION_ID,
            active = true,
            addedAt = now(),
        )
        val others = _accounts.value.filterNot { it.guid == DemoConfig.GUID }.map { it.copy(active = false) }
        save(others + demo)
        return demo
    }

    fun switchTo(guid: String) {
        val updated = _accounts.value.map { it.copy(active = it.guid == guid) }
        save(updated)
    }

    fun delete(guid: String) {
        val remaining = _accounts.value.filterNot { it.guid == guid }
        val next = remaining.firstOrNull()
        val updated = if (next != null) {
            remaining.map { it.copy(active = it.guid == next.guid) }
        } else remaining
        save(updated)
    }

    fun logout() {
        save(emptyList())
        storage.remove(SecureKeys.ACCOUNTS)
    }

    suspend fun refreshSessionIfStale(maxAgeMillis: Long = 30 * 60 * 1000L): Boolean {
        val account = _activeAccount.value ?: return false
        if (account.guid == DemoConfig.GUID || account.sid.isBlank()) return false
        if (now() - lastRefreshAt < maxAgeMillis) return false
        return refreshSession()
    }

    /** Продление сессии по sid (вызывается при 401/403 и фоновой проверкой). */
    suspend fun refreshSession(): Boolean {
        val account = _activeAccount.value ?: return false
        if (account.guid == DemoConfig.GUID || account.sid.isBlank()) return false
        if (now() - lastRefreshAt < 15_000L) return false
        return refreshMutex.withLock {
            if (now() - lastRefreshAt < 15_000L) return@withLock false
            lastRefreshAt = now()
            runCatching {
                val response = api.login(
                    orbitaBody(
                        "apikey" to account.apikey.ifBlank { AppConfig.PUBLIC_API_KEY },
                        "sid" to account.sid,
                    ),
                )
                if (!response.success) return@runCatching false
                val sessionId = response.data?.sessionId.orEmpty()
                val updated = _accounts.value.map { sibling ->
                    if (sibling.sid.isNotBlank() && sibling.sid == account.sid) {
                        sibling.copy(sessionId = sessionId.ifBlank { sibling.sessionId })
                    } else sibling
                }
                save(updated)
                true
            }.getOrDefault(false)
        }
    }
}

private fun StoredAccount.toAccount(): Account = Account(
    guid = guid,
    apikey = apikey,
    name = name,
    grade = grade,
    school = school,
    schoolGuid = schoolGuid,
    schoolId = schoolId,
    role = runCatching { Role.valueOf(role) }.getOrDefault(Role.STUDENT),
    sex = sex,
    sid = sid,
    sessionId = sessionId,
    active = active,
    addedAt = addedAt,
)

fun Throwable.friendlyMessage(): String {
    val text = message.orEmpty()
    return when {
        text.contains("timeout", ignoreCase = true) -> "Сервер не отвечает (таймаут)"
        text.contains("UnknownHost", ignoreCase = true) -> "Нет соединения с интернетом"
        text.contains("Connect", ignoreCase = true) -> "Сервер недоступен"
        text.isNotBlank() -> text
        else -> "Неизвестная ошибка сети"
    }
}
