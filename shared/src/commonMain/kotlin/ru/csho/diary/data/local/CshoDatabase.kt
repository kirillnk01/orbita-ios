package ru.csho.diary.data.local

import ru.orbita.shared.data.local.OrbitaDatabase
import ru.orbita.shared.platform.createDatabase

typealias CshoDatabase = OrbitaDatabase

suspend fun <R> CshoDatabase.withTx(block: suspend () -> R): R = block()

object DatabaseFactory {
    fun build(): CshoDatabase = createDatabase()
}
