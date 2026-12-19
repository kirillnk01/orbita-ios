package ru.csho.diary.core

import ru.csho.diary.platform.platformDeleteFile
import ru.csho.diary.platform.platformFileExists
import ru.csho.diary.platform.platformWriteFile

object AvatarStore {
    private const val PREFIX = "avatar_"

    fun save(bytes: ByteArray): String? {
        val name = "$PREFIX${DateTools.nowMillis()}.img"
        return platformWriteFile(name, bytes)?.let { "avatar:$name" }
    }

    fun delete(path: String) {
        if (path.isBlank()) return
        val name = path.removePrefix("avatar:")
        platformDeleteFile(name)
    }

    fun exists(path: String): Boolean = path.isNotBlank() && platformFileExists(path.removePrefix("avatar:"))
}
