package ru.orbita.shared.data.repo

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import ru.orbita.shared.core.AppConfig
import ru.orbita.shared.platform.createPlatformHttpClient

/** Объявление из публичного Google Документа: текст и ссылка. */
data class Announcement(
    val text: String,
    val url: String,
)

/**
 * Динамические объявления из публичного Google Документа (порт Android-версии).
 * Формат строки: «Текст объявления (ссылка)».
 */
class AnnouncementsRepository {
    private val client = createPlatformHttpClient {}
    private val pattern = Regex("""([^()\r\n]+?)\s*\(([^()\s]+)\)""")

    private fun exportUrl(raw: String): String {
        val base = raw.trim()
        if (!base.contains("docs.google.com/document/")) return base
        val id = base.substringAfter("/document/d/").substringBefore('/').substringBefore('?')
        return if (id.isBlank()) base
        else "https://docs.google.com/document/d/$id/export?format=txt"
    }

    fun parse(text: String): List<Announcement> {
        val clean = text.replace("\uFEFF", "")
        return clean.lines()
            .flatMap { line -> pattern.findAll(line) }
            .mapNotNull { match ->
                val body = match.groupValues[1].trim().trim('-', '•', '*', ' ')
                val url = match.groupValues[2].trim()
                if (body.isBlank()) return@mapNotNull null
                val lower = url.lowercase()
                val allowed = lower.startsWith("https://") || lower.startsWith("chso://")
                if (!allowed) null else Announcement(body, url)
            }
            .distinct()
    }

    suspend fun load(): List<Announcement> = runCatching {
        val response = client.get(exportUrl(AppConfig.ANNOUNCEMENT_DOC_URL)) {
            header(HttpHeaders.UserAgent, AppConfig.USER_AGENT)
        }
        val body = response.bodyAsText()
        if (body.contains("<html", ignoreCase = true)) emptyList() else parse(body)
    }.getOrDefault(emptyList())
}
