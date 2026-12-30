@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package ru.csho.diary.platform

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.Foundation.*
import platform.UIKit.UIApplication
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import ru.orbita.shared.platform.FileService
import ru.orbita.shared.platform.NotificationsService
import ru.orbita.shared.platform.PhotoPickerService
import ru.orbita.shared.platform.openExternalUrl

private fun documentsDir(): String {
    val dir = (NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).firstOrNull() as? String)
        ?: NSTemporaryDirectory()
    NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
    return dir
}

private fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pinned -> NSData.dataWithBytes(pinned.addressOf(0), size.toULong()) }
}

private fun NSData.toByteArray(): ByteArray {
    val len = length.toInt()
    if (len <= 0) return ByteArray(0)
    val ptr = bytes ?: return ByteArray(0)
    return ptr.reinterpret<ByteVar>().readBytes(len)
}

actual fun platformOpenUrl(url: String) = openExternalUrl(url)
actual fun platformToast(message: String) = Unit

actual fun platformSetAppIcon(dark: Boolean) {
    dispatch_async(dispatch_get_main_queue()) {
        runCatching {
            val app = UIApplication.sharedApplication
            val target = if (dark) "AppIconDark" else null
            if (app.alternateIconName != target) {
                app.setAlternateIconName(target, completionHandler = { _ -> })
            }
        }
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

actual fun platformWriteFile(fileName: String, bytes: ByteArray): String? = runCatching {
    val path = "${documentsDir()}/$fileName"
    val data = bytes.toNSData()
    val ok = data.writeToFile(path, atomically = true)
    if (ok) path else null
}.getOrNull()

actual fun platformReadFile(path: String): ByteArray? = runCatching {
    if (path.isBlank()) return null
    val data = NSData.dataWithContentsOfFile(path) ?: return null
    data.toByteArray()
}.getOrNull()

actual fun platformFileExists(path: String): Boolean =
    path.isNotBlank() && NSFileManager.defaultManager.fileExistsAtPath(path)

actual fun platformDeleteFile(path: String) {
    if (path.isNotBlank()) runCatching { NSFileManager.defaultManager.removeItemAtPath(path, null) }
}

actual fun platformBatteryIgnored(): Boolean = true
actual fun platformRequestBattery() = Unit

actual fun platformBiometricAvailable(): Boolean = BiometricService().isAvailable()
actual fun platformAuthenticateBiometric(reason: String, onResult: (Boolean) -> Unit) {
    BiometricService().authenticate(reason) { ok -> onResult(ok) }
}

actual fun platformCanPostNotifications(): Boolean = NotificationsService().canPost()
actual fun platformTestNotification(): Boolean = NotificationsService().notifyTest()
actual fun platformNotifyGrades(id: Int, title: String, text: String): Boolean {
    return runCatching {
        NotificationsService().notifyGrade(id, title, text, true)
        true
    }.getOrDefault(false)
}


actual fun platformEncodePng(width: Int, height: Int, pixels: IntArray): ByteArray? =
    ru.csho.diary.core.PngCodec.encode(width, height, pixels)

actual fun platformAppVersionName(): String = "41.02.05"
actual val platformIsDebug: Boolean = true
