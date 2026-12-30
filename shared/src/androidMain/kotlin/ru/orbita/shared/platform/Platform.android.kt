package ru.orbita.shared.platform

import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.LifecycleOwner
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.Dispatchers
import ru.orbita.shared.OrbitaAndroid
import ru.orbita.shared.core.AppConfig
import ru.orbita.shared.data.local.OrbitaDatabase
import ru.orbita.shared.data.local.OrbitaMigrations
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors

actual fun platformSettingsPath(): String =
    File(OrbitaAndroid.appContext.filesDir, "${AppConfig.SETTINGS_NAME}.preferences_pb").absolutePath

actual fun createDatabase(): OrbitaDatabase =
    Room.databaseBuilder(
        OrbitaAndroid.appContext,
        OrbitaDatabase::class.java,
        AppConfig.DB_NAME,
    ).setDriver(BundledSQLiteDriver())
        .addMigrations(OrbitaMigrations.MIGRATION_1_2)
        .build()

actual fun createPlatformHttpClient(config: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(OkHttp) { config() }

actual fun openExternalUrl(url: String) {
    runCatching {
        val context = OrbitaAndroid.appContext
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

actual fun renderReportCardPng(lines: List<String>): ByteArray {
    val width = 1080
    val lineHeight = 56
    val height = 140 + lines.size.coerceAtLeast(1) * lineHeight
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)
    val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22103C")
        textSize = 48f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3A2A55")
        textSize = 34f
    }
    var y = 80f
    lines.forEachIndexed { index, line ->
        canvas.drawText(line.take(52), 48f, y, if (index == 0) title else body)
        y += lineHeight
    }
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    bitmap.recycle()
    return out.toByteArray()
}

actual class NotificationsService {
    private val context: Context get() = OrbitaAndroid.appContext
    private val manager: NotificationManager
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    actual fun ensureChannels() {
        val channel = NotificationChannel(
            AppConfig.NOTIFICATION_CHANNEL_GRADES_V2,
            "Новые оценки",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Каждая новая отметка отдельным уведомлением"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    actual fun canPost(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    actual fun notifyGrade(id: Int, title: String, text: String, high: Boolean) {
        if (!canPost()) return
        ensureChannels()
        val notification = android.app.Notification.Builder(context, AppConfig.NOTIFICATION_CHANNEL_GRADES_V2)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(3000 + (id and 0x3FFFFFFF), notification) }
    }

    actual fun notifyTest(): Boolean {
        if (!canPost()) return false
        ensureChannels()
        val notification = android.app.Notification.Builder(context, AppConfig.NOTIFICATION_CHANNEL_GRADES_V2)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("Тестовое уведомление")
            .setContentText("Если вы видите это уведомление, «Орбита» может присылать пуши")
            .setAutoCancel(true)
            .build()
        return runCatching { manager.notify(1005, notification); true }.getOrDefault(false)
    }

    actual fun scheduleReminder(id: Int, title: String, text: String, delaySeconds: Long) {
        Handler(Looper.getMainLooper()).postDelayed({ notifyGrade(id, title, text) }, delaySeconds * 1000L)
    }
}

actual class BiometricService {
    actual fun isAvailable(): Boolean =
        BiometricManager.from(OrbitaAndroid.appContext)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

    actual fun authenticate(reason: String, onResult: (Boolean) -> Unit) {
        val activity = OrbitaAndroid.currentActivity as? androidx.fragment.app.FragmentActivity
        if (activity == null) {
            onResult(false)
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onResult(true)
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onResult(false)
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Орбита")
                .setSubtitle(reason)
                .setNegativeButtonText("Отмена")
                .build(),
        )
    }
}

actual class FileService {
    actual fun shareFile(fileName: String, mimeType: String, bytes: ByteArray): Boolean = runCatching {
        val context = OrbitaAndroid.appContext
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.orbita.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Сохранить или отправить").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    actual fun pickFile(mimeType: String, onPicked: (ByteArray?, String?) -> Unit) {
        val activity = OrbitaAndroid.currentActivity as? androidx.fragment.app.FragmentActivity
        if (activity == null) {
            onPicked(null, null)
            return
        }
        val key = "orbita-pick-file-${System.nanoTime()}"
        val launcher = activity.activityResultRegistry.register(
            key,
            activity as LifecycleOwner,
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri == null) onPicked(null, null)
            else runCatching {
                val bytes = activity.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                onPicked(bytes, uri.lastPathSegment)
            }.onFailure { onPicked(null, null) }
        }
        launcher.launch(arrayOf(mimeType))
    }

    actual fun saveFile(fileName: String, mimeType: String, bytes: ByteArray): Boolean = runCatching {
        val dir = File(OrbitaAndroid.appContext.filesDir, "backups").apply { mkdirs() }
        File(dir, fileName).writeBytes(bytes)
        true
    }.getOrDefault(false)
}

actual class PhotoPickerService {
    actual fun pickPhoto(onPicked: (ByteArray?) -> Unit) {
        val activity = OrbitaAndroid.currentActivity as? androidx.fragment.app.FragmentActivity
        if (activity == null) {
            onPicked(null)
            return
        }
        val key = "orbita-pick-photo-${System.nanoTime()}"
        val launcher = activity.activityResultRegistry.register(
            key,
            activity as LifecycleOwner,
            ActivityResultContracts.GetContent(),
        ) { uri ->
            if (uri == null) onPicked(null)
            else runCatching {
                val bytes = activity.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                onPicked(bytes)
            }.onFailure { onPicked(null) }
        }
        launcher.launch("image/*")
    }
}

actual class BackgroundRefreshService {
    actual fun register() {}
    actual fun schedule() {
        runCatching {
            val context = OrbitaAndroid.appContext
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, OrbitaRefreshReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                4001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + 15 * 60 * 1000L,
                15 * 60 * 1000L,
                pending,
            )
        }
    }
}

class OrbitaRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        NotificationsService().notifyGrade(9001, "Орбита", "Проверьте новые оценки")
    }
}

@Composable
actual fun PlatformEsiaWebView(
    startUrl: String,
    fallbackUrl: String,
    onSid: (String) -> Unit,
    onError: (String) -> Unit,
    onClose: () -> Unit,
) {
    var status by remember { mutableStateOf("Загрузка Госуслуг…") }
    Box(modifier = Modifier.fillMaxSize().background(ComposeColor.White)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                val web = android.webkit.WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    webViewClient = object : android.webkit.WebViewClient() {
                        private var handled = false
                        private var usedFallback = false

                        private fun trusted(uri: Uri): Boolean {
                            if (uri.scheme?.lowercase() != "https") return false
                            val host = uri.host.orEmpty().lowercase()
                            return listOf("orb.ru", "gosuslugi.ru", "gu-st.ru").any { domain ->
                                host == domain || host.endsWith(".$domain")
                            }
                        }

                        private fun checkCookie(url: String): Boolean {
                            if (handled) return true
                            val raw = android.webkit.CookieManager.getInstance().getCookie(url).orEmpty()
                            val sso = raw.split(';').map { it.trim() }
                                .firstOrNull { it.startsWith("X1_SSO=", ignoreCase = true) }
                                ?.substringAfter('=')?.trim()
                            if (!sso.isNullOrBlank()) {
                                handled = true
                                onSid(sso)
                                return true
                            }
                            return false
                        }

                        override fun shouldOverrideUrlLoading(
                            view: android.webkit.WebView,
                            request: android.webkit.WebResourceRequest,
                        ): Boolean {
                            if (!request.isForMainFrame) return false
                            val uri = request.url
                            if (!trusted(uri)) return true
                            val sid = uri.getQueryParameter("sid")
                            if (!sid.isNullOrBlank()) {
                                handled = true
                                onSid(sid)
                                return true
                            }
                            val code = uri.getQueryParameter("code")
                            checkCookie(uri.toString())
                            if (handled) return true
                            val finalHost = uri.host.equals(AppConfig.DASHBOARD_HOST, true) ||
                                (uri.host.equals(AppConfig.ESIA_HOST, true) && (uri.path.isNullOrBlank() || uri.path == "/"))
                            if (!code.isNullOrBlank() && finalHost) {
                                handled = true
                                onSid(code)
                                return true
                            }
                            return false
                        }

                        override fun onPageStarted(view: android.webkit.WebView?, url: String?, favicon: Bitmap?) {
                            status = "Проверяем вход…"
                            if (!url.isNullOrBlank()) checkCookie(url)
                        }

                        override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                            if (url.isNullOrBlank()) return
                            status = "Ожидание входа…"
                            checkCookie(url)
                            if (handled) return
                            val uri = Uri.parse(url)
                            if (trusted(uri) && uri.host.orEmpty().endsWith("orb.ru")) {
                                view?.evaluateJavascript(
                                    "(function(){try{var out={};var inputs=document.querySelectorAll('input[name]');" +
                                        "for(var i=0;i<inputs.length;i++){var n=String(inputs[i].name);" +
                                        "if(/^(code|state|sid)$/i.test(n))out[n.toLowerCase()]=inputs[i].value||'';}" +
                                        "return JSON.stringify({code:out.code||out.sid||'',state:out.state||'',url:location.href});}" +
                                        "catch(e){return null;}})()",
                                ) { result ->
                                    if (handled || result.isNullOrBlank() || result == "null") return@evaluateJavascript
                                    val parsed = runCatching {
                                        ru.orbita.shared.data.remote.AppJson.instance.parseToJsonElement(
                                            ru.orbita.shared.data.remote.AppJson.instance.parseToJsonElement(result).toString()
                                                .trim('"').replace("\\\"", "\""),
                                        ).let { it as? kotlinx.serialization.json.JsonObject }
                                    }.getOrNull() ?: return@evaluateJavascript
                                    val sid = (parsed["sid"] ?: parsed["code"])?.let {
                                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                                    }
                                    if (!sid.isNullOrBlank()) {
                                        handled = true
                                        onSid(sid)
                                    }
                                }
                            }
                        }

                        override fun onReceivedError(
                            view: android.webkit.WebView?,
                            request: android.webkit.WebResourceRequest,
                            error: android.webkit.WebResourceError,
                        ) {
                            if (!request.isForMainFrame) return
                            status = "Не удалось открыть страницу Госуслуг"
                            onError("Нет соединения с порталом Госуслуг")
                        }
                    }
                }
                android.webkit.CookieManager.getInstance().setAcceptCookie(true)
                android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
                android.webkit.CookieManager.getInstance().removeAllCookies(null)
                web.loadUrl(startUrl)
                web
            },
        )
        Text(
            status,
            color = ComposeColor.DarkGray,
            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
        )
    }
}
