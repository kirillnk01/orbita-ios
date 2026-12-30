package ru.csho.diary.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Иконка приложения на рабочем столе: светлая и тёмная.
 *
 * В манифесте у [MainActivity] нет LAUNCHER-фильтра: запуск идёт через
 * `activity-alias` — `LauncherLight` (включён по умолчанию) и `LauncherDark`.
 * Переключение безопасное: сначала включаем целевой алиас, затем выключаем
 * старый с флагом [PackageManager.DONT_KILL_APP], поэтому открытое
 * приложение не падает при смене иконки.
 */
object AppIconManager {
    private const val PREFS = "app_icon"
    private const val KEY_APPLIED = "applied_alias"
    const val ALIAS_LIGHT = "LauncherLight"
    const val ALIAS_DARK = "LauncherDark"

    /** Все алиасы-ярлыки из манифеста. */
    fun allAliasNames(): List<String> = listOf(ALIAS_LIGHT, ALIAS_DARK)

    fun aliasName(iconDark: Boolean): String = if (iconDark) ALIAS_DARK else ALIAS_LIGHT

    /** false — светлая (по умолчанию), true — тёмная (выбрана вручную в настройках). */
    fun resolve(iconDark: Boolean): String = aliasName(iconDark)

    /** Включает нужный алиас и выключает старый. Возвращает имя алиаса. */
    fun apply(context: Context, iconDark: Boolean): String {
        val alias = resolve(iconDark)
        val other = aliasName(!iconDark)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_APPLIED, null) == alias) return alias
        val pm = context.packageManager
        val pkg = context.packageName
        runCatching {
            // Сначала включаем целевой алиас, затем выключаем старый: иначе
            // на мгновение на рабочем столе не остаётся ни одного ярлыка.
            pm.setComponentEnabledSetting(
                findComponent(pm, pkg, alias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            pm.setComponentEnabledSetting(
                findComponent(pm, pkg, other),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
            prefs.edit().putString(KEY_APPLIED, alias).apply()
            notifyLauncher(context)
        }
        return alias
    }

    /**
     * Имя класса алиаса берётся из манифеста, а не из applicationId: у флейворов
     * с другим applicationId (debug, RuStore) класс всё равно лежит в namespace
     * `ru.csho.diary`, и `ComponentName(pkg, "$pkg.$alias")` не находит его.
     */
    private fun findComponent(pm: PackageManager, pkg: String, alias: String): ComponentName {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(pkg)
        @Suppress("DEPRECATION")
        val activities = pm.queryIntentActivities(intent, PackageManager.MATCH_DISABLED_COMPONENTS)
        val info = activities.firstOrNull { ri ->
            val name = ri.activityInfo?.name ?: return@firstOrNull false
            ri.activityInfo.packageName == pkg && (name == alias || name.endsWith(".$alias"))
        }?.activityInfo
        val name = info?.name ?: "ru.csho.diary.$alias"
        return ComponentName(pkg, name)
    }

    /** Просим лаунчер перечитать ярлык (на старых Android без этого значок не всегда меняется). */
    fun notifyLauncher(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_CONFIGURATION_CHANGED)
            context.sendBroadcast(intent)
        }
        runCatching {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE)
            launcherApps?.javaClass
        }
    }
}
