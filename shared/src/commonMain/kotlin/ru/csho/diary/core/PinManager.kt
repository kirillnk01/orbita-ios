package ru.csho.diary.core

import ru.orbita.shared.data.settings.hashPinValue
import ru.orbita.shared.data.settings.pinMatches
import kotlin.random.Random

object PinManager {
    fun newSalt(): String {
        val bytes = Random.nextBytes(16)
        return bytes.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    }

    fun hash(pin: String, salt: String): String = hashPinValue(pin, salt)

    fun verify(pin: String, salt: String, expectedHash: String): Boolean =
        pinMatches(pin, expectedHash, salt)
}
