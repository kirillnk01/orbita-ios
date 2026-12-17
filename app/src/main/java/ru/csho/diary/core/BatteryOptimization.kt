package ru.csho.diary.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * Проверка и запрос исключения из оптимизации батареи (Android 6.0+).
 */
object BatteryOptimization {

    /** true, если системе разрешено не ограничивать приложение в фоне. */
    fun isIgnoring(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val manager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return manager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Показывает прямой системный запрос на исключение из оптимизации.
     * Если прошивка его блокирует — открывает список оптимизации или
     * экран сведений о приложении. Возвращает false, если ничего не открылось.
     */
    @SuppressLint("BatteryLife")
    fun request(context: Context): Boolean {
        val packageUri = Uri.parse("package:${context.packageName}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (start(context, direct)) return true
            val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (start(context, list)) return true
        }
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return start(context, details)
    }

    private fun start(context: Context, intent: Intent): Boolean =
        runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
}
