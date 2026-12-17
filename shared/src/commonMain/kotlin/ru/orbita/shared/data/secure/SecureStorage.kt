package ru.orbita.shared.data.secure

interface SecureStorage {
    fun put(key: String, value: String)
    fun get(key: String): String?
    fun remove(key: String)
}

expect fun createSecureStorage(): SecureStorage

object SecureKeys {
    const val ACCOUNTS = "orbita.accounts.v1"
    const val PIN_HASH = "orbita.pin.hash"
    const val PIN_SALT = "orbita.pin.salt"
}
