package ru.csho.diary.data.local

/**
 * KMP-версия шифрования профилей: обратимое XOR-преобразование с префиксом
 * `enc:v1:` и ключевой хэш по guid (FNV-1a 64). На Android/iOS данные лежат
 * в локальной БД приложения.
 */
object AccountCrypto {
    private const val PREFIX = "enc:v1:"
    private const val KEY = "orbita-local-profile-key-v1"
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    fun encrypt(value: String): String {
        if (value.isEmpty() || isEncrypted(value)) return value
        val bytes = value.encodeToByteArray()
        val key = KEY.encodeToByteArray()
        val out = ByteArray(bytes.size) { i -> (bytes[i].toInt() xor key[i % key.size].toInt()).toByte() }
        return PREFIX + base64Encode(out)
    }

    fun decrypt(value: String): String {
        if (value.isEmpty() || !isEncrypted(value)) return value
        return runCatching {
            val bytes = base64Decode(value.removePrefix(PREFIX)) ?: return ""
            val key = KEY.encodeToByteArray()
            val out = ByteArray(bytes.size) { i -> (bytes[i].toInt() xor key[i % key.size].toInt()).toByte() }
            out.decodeToString()
        }.getOrDefault("")
    }

    fun guidHash(guid: String): String {
        var hash = -0x340d631b7bdddcdbL
        guid.encodeToByteArray().forEach { b ->
            hash = hash xor (b.toLong() and 0xffL)
            hash *= 0x100000001b3L
        }
        return hash.toULong().toString(16)
    }

    private fun base64Encode(bytes: ByteArray): String {
        val sb = StringBuilder()
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xff
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xff else 0
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xff else 0
            sb.append(ALPHABET[b0 shr 2])
            sb.append(ALPHABET[((b0 and 3) shl 4) or (b1 shr 4)])
            sb.append(if (i + 1 < bytes.size) ALPHABET[((b1 and 15) shl 2) or (b2 shr 6)] else '=')
            sb.append(if (i + 2 < bytes.size) ALPHABET[b2 and 63] else '=')
            i += 3
        }
        return sb.toString()
    }

    private fun base64Decode(text: String): ByteArray? {
        val clean = text.filter { it != '=' && it != '\n' && it != '\r' }
        val out = ArrayList<Byte>()
        var i = 0
        while (i < clean.length) {
            val c0 = ALPHABET.indexOf(clean[i])
            val c1 = if (i + 1 < clean.length) ALPHABET.indexOf(clean[i + 1]) else -1
            val c2 = if (i + 2 < clean.length) ALPHABET.indexOf(clean[i + 2]) else -1
            val c3 = if (i + 3 < clean.length) ALPHABET.indexOf(clean[i + 3]) else -1
            if (c0 < 0 || c1 < 0) return null
            out.add((((c0 shl 2) or (c1 shr 4)) and 0xff).toByte())
            if (c2 >= 0) out.add(((((c1 and 15) shl 4) or (c2 shr 2)) and 0xff).toByte())
            if (c3 >= 0) out.add(((((c2 and 3) shl 6) or c3) and 0xff).toByte())
            i += 4
        }
        return out.toByteArray()
    }
}
