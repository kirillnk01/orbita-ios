package ru.csho.diary.core

import ru.csho.diary.domain.model.Grade
import ru.csho.diary.platform.platformCanPostNotifications
import ru.csho.diary.platform.platformNotifyGrades
import ru.csho.diary.platform.platformTestNotification

object Notifications {
    fun createChannels(context: Any? = null) = Unit

    fun notifyGrades(context: Any? = null, grades: List<Grade>, timeoutSec: Int = 30) {
        grades.forEachIndexed { index, grade ->
            val title = "Новая оценка: ${grade.subject}"
            val text = listOf(grade.value.toString(), grade.typeName).filter { it.isNotBlank() }.joinToString(" · ")
            platformNotifyGrades(gradeNotificationId(grade) + index, title, text)
        }
    }

    fun gradeNotificationId(grade: Grade): Int = (grade.id.hashCode() and 0x7fffffff) % 100000

    fun homework(context: Any? = null, count: Int, preview: String) = Unit
    fun schedule(context: Any? = null, text: String) = Unit
    fun reminder(context: Any? = null, id: Int, title: String, text: String) = Unit
    fun quarterResults(context: Any? = null, info: Any?) = Unit

    fun testNotification(context: Any? = null): Boolean = platformTestNotification()
    fun canPost(context: Any? = null): Boolean = platformCanPostNotifications()
}
