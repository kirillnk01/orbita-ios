package ru.orbita.shared.platform

import androidx.compose.runtime.Composable
import ru.orbita.shared.data.local.OrbitaDatabase

expect fun platformSettingsPath(): String
expect fun createDatabase(): OrbitaDatabase
expect fun createPlatformHttpClient(config: io.ktor.client.HttpClientConfig<*>.() -> Unit): io.ktor.client.HttpClient
expect fun openExternalUrl(url: String)
expect fun renderReportCardPng(lines: List<String>): ByteArray

expect class NotificationsService() {
    fun ensureChannels()
    fun canPost(): Boolean
    fun notifyGrade(id: Int, title: String, text: String, high: Boolean = true)
    fun notifyTest(): Boolean
    fun scheduleReminder(id: Int, title: String, text: String, delaySeconds: Long)
}

expect class BiometricService() {
    fun isAvailable(): Boolean
    fun authenticate(reason: String, onResult: (Boolean) -> Unit)
}

expect class FileService() {
    fun shareFile(fileName: String, mimeType: String, bytes: ByteArray): Boolean
    fun pickFile(mimeType: String, onPicked: (ByteArray?, String?) -> Unit)
    fun saveFile(fileName: String, mimeType: String, bytes: ByteArray): Boolean
}

expect class PhotoPickerService() {
    fun pickPhoto(onPicked: (ByteArray?) -> Unit)
}

expect class BackgroundRefreshService() {
    fun register()
    fun schedule()
}

@Composable
expect fun PlatformEsiaWebView(
    startUrl: String,
    fallbackUrl: String,
    onSid: (String) -> Unit,
    onError: (String) -> Unit,
    onClose: () -> Unit,
)
