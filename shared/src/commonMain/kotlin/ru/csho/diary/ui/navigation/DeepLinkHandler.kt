package ru.csho.diary.ui.navigation

object DeepLinkHandler {
    const val SCHEME = "chso"

    fun routeFor(uri: String?): String? {
        if (uri == null) return null
        val prefix = "$SCHEME://"
        if (!uri.startsWith(prefix, ignoreCase = true)) return null
        val rest = uri.substring(prefix.length)
        val host = rest.substringBefore('/').substringBefore('?').lowercase()
        if (host.isBlank()) return null
        UpdateDeepLink.routeFor(host)?.let { return it }
        val path = rest.substringAfter('/', "")
        return when (host) {
            "tabel" -> "tabel"
            "schedule" -> "schedule"
            "grades" -> "grades"
            "tools" -> if (path.startsWith("calculator")) "calculator" else "tools"
            "notes" -> "notes"
            "search" -> "search"
            "settings" -> "settings"
            "demo" -> "demo"
            "holiday" -> "holiday"
            "report_card" -> "report_card"
            else -> null
        }
    }

    fun routeForRaw(raw: String?): String? = routeFor(raw)
}
