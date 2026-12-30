package ru.csho.diary.platform

import ru.orbita.shared.platform.BiometricService
import ru.orbita.shared.platform.FileService
import ru.orbita.shared.platform.NotificationsService
import ru.orbita.shared.platform.PhotoPickerService
import ru.orbita.shared.platform.openExternalUrl

actual fun platformOpenUrl(url: String) = openExternalUrl(url)
actual fun platformSetAppIcon(dark: Boolean) = Unit
actual fun platformToast(message: String) {
    runCatching {
        android.widget.Toast.makeText(
            ru.orbita.shared.OrbitaAndroid.appContext,
            message,
            android.widget.Toast.LENGTH_SHORT,
        ).show()
    }
}
actual fun platformShareFile(fileName: String, mimeType: String, bytes: ByteArray): Boolean =
    FileService().shareFile(fileName, mimeType, bytes)
actual fun platformSaveImageToGallery(fileName: String, bytes: ByteArray): Boolean =
    FileService().shareFile(fileName, "image/png", bytes)
actual fun platformPickFile(mimeType: String, onResult: (ByteArray?, String?) -> Unit) {
    FileService().pickFile(mimeType) { bytes, name -> onResult(bytes, name) }
}
actual fun platformPickImage(onResult: (ByteArray?) -> Unit) {
    PhotoPickerService().pickPhoto { bytes -> onResult(bytes) }
}
actual fun platformWriteFile(fileName: String, bytes: ByteArray): String? =
    if (FileService().saveFile(fileName, "application/octet-stream", bytes)) fileName else null
actual fun platformReadFile(path: String): ByteArray? = null
actual fun platformFileExists(path: String): Boolean = path.isNotBlank()
actual fun platformDeleteFile(path: String) = Unit
actual fun platformBatteryIgnored(): Boolean = true
actual fun platformRequestBattery() = Unit
actual fun platformBiometricAvailable(): Boolean = BiometricService().isAvailable()
actual fun platformAuthenticateBiometric(reason: String, onResult: (Boolean) -> Unit) {
    BiometricService().authenticate(reason) { ok -> onResult(ok) }
}
actual fun platformCanPostNotifications(): Boolean = NotificationsService().canPost()
actual fun platformTestNotification(): Boolean = NotificationsService().notifyTest()
actual fun platformNotifyGrades(id: Int, title: String, text: String): Boolean = runCatching {
    NotificationsService().notifyGrade(id, title, text, true)
    true
}.getOrDefault(false)
actual fun platformEncodePng(width: Int, height: Int, pixels: IntArray): ByteArray? =
    ru.csho.diary.core.PngCodec.encode(width, height, pixels)
actual fun platformAppVersionName(): String = "40.09.05"
actual val platformIsDebug: Boolean = true
