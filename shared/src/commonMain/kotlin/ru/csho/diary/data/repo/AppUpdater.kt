package ru.csho.diary.data.repo

data class UpdateInfo(
    val tag: String,
    val version: String,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val sizeBytes: Long,
    val publishedAt: String,
    val pageUrl: String,
) {
    val sizeLabel: String
        get() = when {
            sizeBytes <= 0L -> ""
            sizeBytes >= 1024L * 1024L -> "${(sizeBytes / (1024.0 * 1024.0) * 10).toInt() / 10.0} МБ"
            else -> "${sizeBytes / 1024L} КБ"
        }
}

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class Ready(val info: UpdateInfo, val file: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}

interface AppUpdater {
    val state: UpdateState
    val prompt: UpdateInfo?
    val currentVersion: String
    val supported: Boolean
    fun check(auto: Boolean = false)
    fun autoCheckOnce(enabled: Boolean)
    fun dismissPrompt()
    fun download(info: UpdateInfo? = null)
    fun install(file: String? = null)
    fun openReleasePage()
    fun reset()
}

/** На iOS обновление идёт через App Store, встроенный апдейтер отключён. */
class NoopAppUpdater : AppUpdater {
    override val state: UpdateState = UpdateState.Idle
    override val prompt: UpdateInfo? = null
    override val currentVersion: String = "32.02.01"
    override val supported: Boolean = false
    override fun check(auto: Boolean) = Unit
    override fun autoCheckOnce(enabled: Boolean) = Unit
    override fun dismissPrompt() = Unit
    override fun download(info: UpdateInfo?) = Unit
    override fun install(file: String?) = Unit
    override fun openReleasePage() = Unit
    override fun reset() = Unit
}
