package ru.orbita.shared.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

@Database(
    entities = [
        AccountEntity::class,
        LessonEntity::class,
        GradeEntity::class,
        SubjectEntity::class,
        PeriodEntity::class,
        PeriodTotalEntity::class,
        HomeworkStateEntity::class,
        NoteEntity::class,
        TeacherNoteEntity::class,
        SubjectConfigEntity::class,
        GradeHistoryEntity::class,
        BellEntity::class,
        SyncMetaEntity::class,
        ArchiveEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@ConstructedBy(OrbitaDatabaseConstructor::class)
abstract class OrbitaDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun lessonDao(): LessonDao
    abstract fun gradeDao(): GradeDao
    abstract fun subjectDao(): SubjectDao
    abstract fun periodDao(): PeriodDao
    abstract fun periodTotalDao(): PeriodTotalDao
    abstract fun homeworkStateDao(): HomeworkStateDao
    abstract fun noteDao(): NoteDao
    abstract fun teacherNoteDao(): TeacherNoteDao
    abstract fun subjectConfigDao(): SubjectConfigDao
    abstract fun gradeHistoryDao(): GradeHistoryDao
    abstract fun bellDao(): BellDao
    abstract fun syncMetaDao(): SyncMetaDao
    abstract fun archiveDao(): ArchiveDao
}

expect object OrbitaDatabaseConstructor : RoomDatabaseConstructor<OrbitaDatabase> {
    override fun initialize(): OrbitaDatabase
}

/** Миграции локальной базы аккаунтов и кэша. */
object OrbitaMigrations {
    /** v1 → v2: имя родителя в профилях (для приветствия и подписи). */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE accounts ADD COLUMN parentName TEXT")
        }
    }
}
