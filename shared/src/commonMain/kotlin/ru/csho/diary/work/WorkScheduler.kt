package ru.csho.diary.work

object WorkScheduler {
    const val KEY_MANUAL = "manual"
    const val KEY_RESULT_MESSAGE = "result_message"
    const val KEY_CHECKED = "checked"
    const val KEY_NEW_COUNT = "new_count"

    fun scheduleAll(context: Any? = null) = Unit
    fun scheduleGrades(context: Any? = null) = Unit
    fun cancelAll(context: Any? = null) = Unit
    fun runGradesNow(context: Any? = null): String = ""
}
