package ru.orbita.shared.ui

import ru.orbita.shared.core.DateTools
import ru.orbita.shared.domain.model.Grade
import ru.orbita.shared.domain.model.Lesson
import ru.orbita.shared.domain.model.Subject

data class SubjectWithGrades(
    val subject: Subject,
    val grades: List<Grade>,
) {
    val hasNewGrades: Boolean get() = grades.any { it.isNew }
    val newGradesCount: Int get() = grades.count { it.isNew }
    val lastGradeDate: String? get() = grades.maxByOrNull { DateTools.parseDate(it.date)?.toEpochDays() ?: Int.MIN_VALUE }?.date
}

object DemoData {
    fun subjects(): List<SubjectWithGrades> {
        val today = DateTools.today()
        fun date(daysAgo: Int): String = DateTools.format(
            kotlinx.datetime.LocalDate.fromEpochDays(today.toEpochDays() - daysAgo),
        )
        fun subject(guid: String, name: String, teacher: String) = Subject(
            subjectGuid = guid,
            name = name,
            journalGuid = "j-$guid",
            teacher = teacher,
            average = 0.0,
            serverMark = null,
            periodName = "I четверть",
            goal = 0,
            hidden = false,
            emoji = "",
            shortName = "",
            tag = "",
            roomHint = "",
        )
        fun grade(subject: Subject, id: String, value: Int, daysAgo: Int, weight: Double = 1.0, isNew: Boolean = false) = Grade(
            id = id,
            subject = subject.name,
            subjectGuid = subject.subjectGuid,
            journalGuid = subject.journalGuid,
            teacher = subject.teacher,
            date = date(daysAgo),
            value = value,
            weight = weight,
            typeName = if (weight > 1.0) "Контрольная" else "Урок",
            comment = "",
            isNew = isNew,
        )
        val algebra = subject("algebra", "Алгебра", "Иванова М. П.")
        val history = subject("history", "История", "Петров А. С.")
        val physics = subject("physics", "Физика", "Смирнов И. В.")
        val literature = subject("literature", "Литература", "Соколова Е. А.")
        val chemistry = subject("chemistry", "Химия", "Кузнецов Д. О.")
        val grades = mapOf(
            algebra to listOf(
                grade(algebra, "a-1", 4, 10),
                grade(algebra, "a-2", 5, 2, weight = 2.0, isNew = true),
                grade(algebra, "a-3", 4, 1, isNew = true),
            ),
            history to listOf(
                grade(history, "h-1", 5, 12),
                grade(history, "h-2", 4, 8),
            ),
            physics to listOf(
                grade(physics, "p-1", 5, 15),
                grade(physics, "p-2", 3, 4, isNew = true),
            ),
            literature to listOf(
                grade(literature, "l-1", 5, 9),
                grade(literature, "l-2", 5, 3),
            ),
            chemistry to listOf(
                grade(chemistry, "c-1", 4, 6),
            ),
        )
        return grades.map { (subject, list) -> SubjectWithGrades(subject, list) }
    }

    fun lessons(): List<Lesson> {
        val today = DateTools.todayString()
        return listOf(
            Lesson(
                id = "demo-l1", date = today, number = 1, timeBegin = "08:30", timeEnd = "09:15",
                subject = "Алгебра", teacher = "Иванова М. П.", cabinet = "204",
                topic = "Квадратные уравнения", homework = "№ 12.4–12.8",
                previousHomework = "", journalGuid = "j-algebra", subjectGuid = "algebra",
                teacherGuid = "t1", gradeType = "Урок", marks = listOf("5"),
                absences = emptyList(), notes = emptyList(), controlWork = false,
                isCustom = false, changed = false,
                status = ru.orbita.shared.domain.model.HomeworkStatus.NONE,
                homeworkNote = "", homeworkPhoto = "", updatedAt = 0L,
            ),
            Lesson(
                id = "demo-l2", date = today, number = 2, timeBegin = "09:25", timeEnd = "10:10",
                subject = "История", teacher = "Петров А. С.", cabinet = "312",
                topic = "Реформы Петра I", homework = "Параграф 14, вопросы",
                previousHomework = "", journalGuid = "j-history", subjectGuid = "history",
                teacherGuid = "t2", gradeType = "Урок", marks = emptyList(),
                absences = emptyList(), notes = emptyList(), controlWork = false,
                isCustom = false, changed = false,
                status = ru.orbita.shared.domain.model.HomeworkStatus.NONE,
                homeworkNote = "", homeworkPhoto = "", updatedAt = 0L,
            ),
            Lesson(
                id = "demo-l3", date = today, number = 3, timeBegin = "10:25", timeEnd = "11:10",
                subject = "Физика", teacher = "Смирнов И. В.", cabinet = "Физика",
                topic = "Законы Ньютона", homework = "Лабораторная работа",
                previousHomework = "", journalGuid = "j-physics", subjectGuid = "physics",
                teacherGuid = "t3", gradeType = "Урок", marks = emptyList(),
                absences = emptyList(), notes = emptyList(), controlWork = true,
                isCustom = false, changed = false,
                status = ru.orbita.shared.domain.model.HomeworkStatus.NONE,
                homeworkNote = "", homeworkPhoto = "", updatedAt = 0L,
            ),
        )
    }
}
