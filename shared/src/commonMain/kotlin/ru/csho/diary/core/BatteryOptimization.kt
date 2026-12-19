package ru.csho.diary.core

import ru.csho.diary.platform.platformBatteryIgnored
import ru.csho.diary.platform.platformRequestBattery

object BatteryOptimization {
    fun isIgnoring(context: Any? = null): Boolean = platformBatteryIgnored()
    fun request(context: Any? = null): Boolean {
        platformRequestBattery()
        return true
    }
}
