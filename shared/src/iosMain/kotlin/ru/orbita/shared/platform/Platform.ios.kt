@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class,
)
package ru.orbita.shared.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.interop.UIKitView
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import platform.BackgroundTasks.BGAppRefreshTask
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGTaskScheduler
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSAttributedString
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSObject
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.Foundation.NSUserDomainMask
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicy
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.NSFontAttributeName
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerMode
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIFont
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UIRectFill
import platform.UIKit.UIViewController
import platform.UIWindow
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import ru.orbita.shared.core.AppConfig
import ru.orbita.shared.data.local.OrbitaDatabase
import ru.orbita.shared.data.remote.AppJson

private const val BG_REFRESH_ID = "ru.orbdiary.ios.refresh"
private var bgRegistered = false
private var retainedDocumentDelegate: Any? = null
private var retainedPhotoDelegate: Any? = null

private fun documentsDir(): String {
    val dir = (NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).firstOrNull() as? String)
        ?: NSTemporaryDirectory()
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = dir,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return dir
}

private fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pinned ->
        NSData(bytes = pinned.addressOf(0), length = size.toULong())
    }
}

private fun NSData.toByteArray(): ByteArray {
    val len = length.toInt()
    if (len <= 0) return ByteArray(0)
    val ptr = bytes ?: return ByteArray(0)
    return ptr.reinterpret<ByteVar>().readBytes(len)
}

private fun topViewController(): UIViewController? {
    val app = UIApplication.sharedApplication
    val windows = app.windows.filterIsInstance<UIWindow>()
    var controller = windows.firstOrNull { it.isKeyWindow() }?.rootViewController
        ?: windows.firstOrNull()?.rootViewController
    while (controller?.presentedViewController != null) {
        controller = controller.presentedViewController
    }
    return controller
}

actual fun platformSettingsPath(): String =
    "${documentsDir()}/${AppConfig.SETTINGS_NAME}.preferences_pb"

actual fun createDatabase(): OrbitaDatabase =
    Room.databaseBuilder<OrbitaDatabase>(
        name = "${documentsDir()}/${AppConfig.DB_NAME}",
    ).setDriver(BundledSQLiteDriver()).build()

actual fun createPlatformHttpClient(config: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(Darwin) { config() }

actual fun openExternalUrl(url: String) {
    runCatching {
        val nsUrl = NSURL(string = url) ?: return
        dispatch_async(dispatch_get_main_queue()) {
            UIApplication.sharedApplication.openURL(
                url = nsUrl,
                options = emptyMap<Any?, Any>(),
                completionHandler = null,
            )
        }
    }
}

actual fun renderReportCardPng(lines: List<String>): ByteArray {
    val width = 1080.0
    val lineHeight = 56.0
    val height = 140.0 + lines.size.coerceAtLeast(1) * lineHeight
    UIGraphicsBeginImageContextWithOptions(CGSizeMake(width, height), true, 1.0)
    UIColor.whiteColor.setFill()
    UIRectFill(CGRectMake(0.0, 0.0, width, height))
    val titleColor = UIColor(red = 0.13, green = 0.06, blue = 0.24, alpha = 1.0)
    val bodyColor = UIColor(red = 0.23, green = 0.16, blue = 0.33, alpha = 1.0)
    val titleFont = UIFont.boldSystemFontOfSize(48.0)
    val bodyFont = UIFont.systemFontOfSize(34.0)
    var y = 80.0
    lines.forEachIndexed { index, line ->
        val attrs: Map<Any?, Any> = if (index == 0) {
            mapOf(NSFontAttributeName to titleFont, NSForegroundColorAttributeName to titleColor)
        } else {
            mapOf(NSFontAttributeName to bodyFont, NSForegroundColorAttributeName to bodyColor)
        }
        val text = NSAttributedString(string = line.take(52), attributes = attrs)
        text.drawAtPoint(CGPointMake(48.0, y))
        y += lineHeight
    }
    val image = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    val data = image?.let { UIImagePNGRepresentation(it) } ?: return ByteArray(0)
    return data.toByteArray()
}

actual class NotificationsService {
    actual fun ensureChannels() {
        runCatching {
            UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
                options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
            ) { _, _ -> }
        }
    }

    actual fun canPost(): Boolean = true

    actual fun notifyGrade(id: Int, title: String, text: String, high: Boolean) {
        runCatching {
            val content = UNMutableNotificationContent()
            content.title = title
            content.body = text
            content.sound = UNNotificationSound.defaultSound
            val request = UNNotificationRequest.requestWithIdentifier(
                identifier = "grade-$id",
                content = content,
                trigger = null,
            )
            UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(
                request = request,
                withCompletionHandler = null,
            )
        }
    }

    actual fun notifyTest(): Boolean {
        notifyGrade(1005, "Тестовое уведомление", "Если вы видите это уведомление, «Орбита» может присылать пуши")
        return true
    }

    actual fun scheduleReminder(id: Int, title: String, text: String, delaySeconds: Long) {
        runCatching {
            val content = UNMutableNotificationContent()
            content.title = title
            content.body = text
            content.sound = UNNotificationSound.defaultSound
            val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
                timeInterval = delaySeconds.toDouble().coerceAtLeast(1.0),
                repeats = false,
            )
            val request = UNNotificationRequest.requestWithIdentifier(
                identifier = "reminder-$id",
                content = content,
                trigger = trigger,
            )
            UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(
                request = request,
                withCompletionHandler = null,
            )
        }
    }
}

actual class BiometricService {
    actual fun isAvailable(): Boolean = runCatching {
        val context = LAContext()
        context.canEvaluatePolicy(
            policy = LAPolicy.LAPolicyDeviceOwnerAuthenticationWithBiometrics,
            error = null,
        )
    }.getOrDefault(false)

    actual fun authenticate(reason: String, onResult: (Boolean) -> Unit) {
        val context = LAContext()
        val available = runCatching {
            context.canEvaluatePolicy(
                policy = LAPolicy.LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                error = null,
            )
        }.getOrDefault(false)
        if (!available) {
            onResult(false)
            return
        }
        context.evaluatePolicy(
            policy = LAPolicy.LAPolicyDeviceOwnerAuthenticationWithBiometrics,
            localizedReason = reason,
        ) { success, _ ->
            dispatch_async(dispatch_get_main_queue()) { onResult(success) }
        }
    }
}

private class DocumentPickerDelegate(
    private val onPicked: (ByteArray?, String?) -> Unit,
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        retainedDocumentDelegate = null
        if (url == null) {
            onPicked(null, null)
            return
        }
        val access = url.startAccessingSecurityScopedResource()
        val data = NSData.dataWithContentsOfURL(url)
        if (access) url.stopAccessingSecurityScopedResource()
        onPicked(data?.toByteArray(), url.lastPathComponent)
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        retainedDocumentDelegate = null
        onPicked(null, null)
    }
}

actual class FileService {
    actual fun shareFile(fileName: String, mimeType: String, bytes: ByteArray): Boolean = runCatching {
        val path = "${NSTemporaryDirectory()}/$fileName"
        bytes.toNSData().writeToFile(path, atomically = true)
        val url = NSURL.fileURLWithPath(path)
        val activity = UIActivityViewController(
            activityItems = listOf(url),
            applicationActivities = null,
        )
        dispatch_async(dispatch_get_main_queue()) {
            val vc = topViewController() ?: return@dispatch_async
            val sourceView = vc.view ?: return@dispatch_async
            activity.popoverPresentationController?.sourceView = sourceView
            activity.popoverPresentationController?.sourceRect = sourceView.bounds
            vc.presentViewController(activity, animated = true, completion = null)
        }
        true
    }.getOrDefault(false)

    actual fun pickFile(mimeType: String, onPicked: (ByteArray?, String?) -> Unit) {
        dispatch_async(dispatch_get_main_queue()) {
            val vc = topViewController()
            if (vc == null) {
                onPicked(null, null)
                return@dispatch_async
            }
            val picker = UIDocumentPickerViewController(
                documentTypes = listOf("public.json"),
                inMode = UIDocumentPickerMode.UIDocumentPickerModeOpen,
            )
            val delegate = DocumentPickerDelegate(onPicked)
            retainedDocumentDelegate = delegate
            picker.delegate = delegate
            vc.presentViewController(picker, animated = true, completion = null)
        }
    }

    actual fun saveFile(fileName: String, mimeType: String, bytes: ByteArray): Boolean = runCatching {
        val dir = "${documentsDir()}/${AppConfig.BACKUP_FOLDER}"
        NSFileManager.defaultManager.createDirectoryAtPath(
            path = dir,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        bytes.toNSData().writeToFile("$dir/$fileName", atomically = true)
    }.getOrDefault(false)
}

private class PhotoPickerDelegate(
    private val onPicked: (ByteArray?) -> Unit,
) : NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val provider = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider
        if (provider == null) {
            retainedPhotoDelegate = null
            onPicked(null)
            return
        }
        provider.loadDataRepresentationForTypeIdentifier("public.image") { data, _ ->
            dispatch_async(dispatch_get_main_queue()) {
                retainedPhotoDelegate = null
                onPicked(data?.toByteArray())
            }
        }
    }
}

actual class PhotoPickerService {
    actual fun pickPhoto(onPicked: (ByteArray?) -> Unit) {
        dispatch_async(dispatch_get_main_queue()) {
            val vc = topViewController()
            if (vc == null) {
                onPicked(null)
                return@dispatch_async
            }
            val config = PHPickerConfiguration()
            config.filter = PHPickerFilter.imagesFilter
            config.selectionLimit = 1
            val picker = PHPickerViewController(configuration = config)
            val delegate = PhotoPickerDelegate(onPicked)
            retainedPhotoDelegate = delegate
            picker.delegate = delegate
            vc.presentViewController(picker, animated = true, completion = null)
        }
    }
}

actual class BackgroundRefreshService {
    actual fun register() {
        if (bgRegistered) return
        bgRegistered = true
        runCatching {
            BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(
                BG_REFRESH_ID,
                null,
            ) { task ->
                task.expirationHandler = {
                    (task as? BGAppRefreshTask)?.setTaskCompletedWithSuccess(false)
                }
                NotificationsService().notifyGrade(9001, "Орбита", "Проверьте новые оценки")
                schedule()
                (task as? BGAppRefreshTask)?.setTaskCompletedWithSuccess(true)
            }
        }
    }

    actual fun schedule() {
        runCatching {
            val request = BGAppRefreshTaskRequest(identifier = BG_REFRESH_ID)
            request.earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(15.0 * 60.0)
            BGTaskScheduler.sharedScheduler.submitTaskRequest(request, null)
        }
    }
}

private class EsiaNavigationDelegate(
    private val onSid: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onStatus: (String) -> Unit,
) : NSObject(), WKNavigationDelegateProtocol {
    private var handled = false

    private fun trusted(url: NSURL?): Boolean {
        if (url == null) return false
        if (url.scheme?.lowercase() != "https") return false
        val host = url.host?.lowercase() ?: return false
        return listOf("orb.ru", "gosuslugi.ru", "gu-st.ru").any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    private fun queryParam(url: String, name: String): String? {
        val query = url.substringAfter('?', "").substringBefore('#')
        if (query.isEmpty()) return null
        return query.split('&')
            .firstOrNull { it.substringBefore('=') == name }
            ?.substringAfter('=', "")
            ?.takeIf { it.isNotBlank() }
    }

    private fun detectCookie(webView: WKWebView, onDone: (Boolean) -> Unit) {
        if (handled) {
            onDone(true)
            return
        }
        webView.configuration.websiteDataStore.httpCookieStore.getAllCookies { cookies ->
            if (handled) {
                dispatch_async(dispatch_get_main_queue()) { onDone(true) }
                return@getAllCookies
            }
            val sso = cookies.mapNotNull { it as? NSHTTPCookie }
                .firstOrNull { it.name.equals("X1_SSO", ignoreCase = true) }
                ?.value
                ?.takeIf { it.isNotBlank() }
            if (sso != null) {
                handled = true
                dispatch_async(dispatch_get_main_queue()) {
                    onSid(sso)
                    onDone(true)
                }
            } else {
                dispatch_async(dispatch_get_main_queue()) { onDone(false) }
            }
        }
    }

    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val url = decidePolicyForNavigationAction.request.URL
        if (decidePolicyForNavigationAction.targetFrame?.isMainFrame == false) {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
            return
        }
        if (!trusted(url)) {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
            return
        }
        val urlString = url?.absoluteString.orEmpty()
        val sid = queryParam(urlString, "sid")
        if (!sid.isNullOrBlank()) {
            handled = true
            onSid(sid)
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
            return
        }
        val code = queryParam(urlString, "code")
        val host = url?.host?.lowercase().orEmpty()
        val path = url?.path.orEmpty()
        detectCookie(webView) { found ->
            if (found) {
                decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
                return@detectCookie
            }
            val finalHost = host == AppConfig.DASHBOARD_HOST.lowercase() ||
                (host == AppConfig.ESIA_HOST.lowercase() && (path.isBlank() || path == "/"))
            if (!code.isNullOrBlank() && finalHost) {
                handled = true
                onSid(code)
                decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
            } else {
                decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
            }
        }
    }

    override fun webView(webView: WKWebView, didStartProvisionalNavigation: WKNavigation?) {
        onStatus("Проверяем вход…")
        detectCookie(webView) { }
    }

    override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
        onStatus("Ожидание входа…")
        detectCookie(webView) { found ->
            if (found || handled) return@detectCookie
            val current = webView.URL
            if (!trusted(current)) return@detectCookie
            val host = current?.host?.lowercase().orEmpty()
            if (!host.endsWith("orb.ru")) return@detectCookie
            val js = "(function(){try{var out={};var inputs=document.querySelectorAll('input[name]');" +
                "for(var i=0;i<inputs.length;i++){var n=String(inputs[i].name);" +
                "if(/^(code|state|sid)$/i.test(n))out[n.toLowerCase()]=inputs[i].value||'';}" +
                "return JSON.stringify({code:out.code||out.sid||'',state:out.state||'',url:location.href});}" +
                "catch(e){return null;}})()"
            webView.evaluateJavaScript(js) { result, _ ->
                if (handled) return@evaluateJavaScript
                val text = result as? String ?: return@evaluateJavaScript
                if (text.isBlank() || text == "null") return@evaluateJavaScript
                val parsed = runCatching {
                    AppJson.instance.parseToJsonElement(text) as? JsonObject
                }.getOrNull() ?: return@evaluateJavaScript
                val sid = (parsed["sid"] ?: parsed["code"])?.let {
                    (it as? JsonPrimitive)?.contentOrNull
                }
                if (!sid.isNullOrBlank()) {
                    handled = true
                    dispatch_async(dispatch_get_main_queue()) { onSid(sid) }
                }
            }
        }
    }

    override fun webView(
        webView: WKWebView,
        didFailProvisionalNavigation: WKNavigation?,
        withError: platform.Foundation.NSError,
    ) {
        if (handled) return
        onStatus("Не удалось открыть страницу Госуслуг")
        onError("Нет соединения с порталом Госуслуг")
    }

    override fun webView(
        webView: WKWebView,
        didFailNavigation: WKNavigation?,
        withError: platform.Foundation.NSError,
    ) {
        if (handled) return
        onStatus("Не удалось открыть страницу Госуслуг")
        onError("Нет соединения с порталом Госуслуг")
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
    val delegateHolder = remember { arrayOfNulls<EsiaNavigationDelegate>(1) }
    Box(modifier = Modifier.fillMaxSize().background(ComposeColor.White)) {
        UIKitView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                val config = WKWebViewConfiguration()
                config.defaultWebpagePreferences.allowsContentJavaScript = true
                config.preferences.javaScriptCanOpenWindowsAutomatically = false
                val web = WKWebView(
                    frame = CGRectMake(0.0, 0.0, 1.0, 1.0),
                    configuration = config,
                )
                val delegate = EsiaNavigationDelegate(
                    onSid = onSid,
                    onError = onError,
                    onStatus = { status = it },
                )
                delegateHolder[0] = delegate
                web.navigationDelegate = delegate
                val dataStore = WKWebsiteDataStore.defaultDataStore()
                val cookieStore = dataStore.httpCookieStore
                cookieStore.getAllCookies { cookies ->
                    cookies.forEach { cookie ->
                        (cookie as? NSHTTPCookie)?.let { cookieStore.deleteCookie(it) }
                    }
                    dataStore.removeDataOfTypes(
                        dataTypes = WKWebsiteDataStore.allWebsiteDataTypes(),
                        modifiedSince = NSDate(timeIntervalSince1970 = 0.0),
                    ) {
                        dispatch_async(dispatch_get_main_queue()) {
                            val nsUrl = NSURL(string = startUrl) ?: return@dispatch_async
                            web.loadRequest(NSURLRequest(URL = nsUrl))
                        }
                    }
                }
                web
            },
        )
        Text(
            text = status,
            color = ComposeColor.DarkGray,
            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
        )
    }
}
