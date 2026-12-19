package ru.csho.diary.core

import kotlin.random.Random
import kotlinx.datetime.Clock

private val ID_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

fun randomId(): String {
    val time = Clock.System.now().toEpochMilliseconds().toString(16)
    val suffix = (1..12).map { ID_CHARS[Random.nextInt(ID_CHARS.length)] }.joinToString("")
    return "$time-$suffix"
}

object Log {
    fun d(tag: String, msg: String, vararg args: Any?) {
        println("[$tag] $msg")
    }
    fun e(tag: String, msg: String, vararg args: Any?) {
        println("[$tag] $msg")
    }
    fun w(tag: String, msg: String, vararg args: Any?) {
        println("[$tag] $msg")
    }
    fun i(tag: String, msg: String, vararg args: Any?) {
        println("[$tag] $msg")
    }
}

object BuildConfig {
    const val DEBUG = true
    const val SHOW_NOTIFICATION_BANNER = false
    const val SHOW_UPDATE_CARD = false
    const val ALLOW_UPDATE_DEEPLINK = false
    const val VERSION_NAME = "32.02.01"
    const val VERSION_CODE = 320201
}
