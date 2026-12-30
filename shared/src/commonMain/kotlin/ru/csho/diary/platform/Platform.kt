package ru.csho.diary.platform

expect fun platformOpenUrl(url: String)
expect fun platformSetAppIcon(dark: Boolean)
expect fun platformToast(message: String)
expect fun platformShareFile(fileName: String, mimeType: String, bytes: ByteArray): Boolean
expect fun platformSaveImageToGallery(fileName: String, bytes: ByteArray): Boolean
expect fun platformPickFile(mimeType: String, onResult: (ByteArray?, String?) -> Unit)
expect fun platformPickImage(onResult: (ByteArray?) -> Unit)
expect fun platformWriteFile(fileName: String, bytes: ByteArray): String?
expect fun platformReadFile(path: String): ByteArray?
expect fun platformFileExists(path: String): Boolean
expect fun platformDeleteFile(path: String): Unit
expect fun platformBatteryIgnored(): Boolean
expect fun platformRequestBattery(): Unit
expect fun platformBiometricAvailable(): Boolean
expect fun platformAuthenticateBiometric(reason: String, onResult: (Boolean) -> Unit)
expect fun platformCanPostNotifications(): Boolean
expect fun platformTestNotification(): Boolean
expect fun platformNotifyGrades(id: Int, title: String, text: String): Boolean
expect fun platformEncodePng(width: Int, height: Int, pixels: IntArray): ByteArray?
expect fun platformAppVersionName(): String
expect val platformIsDebug: Boolean
