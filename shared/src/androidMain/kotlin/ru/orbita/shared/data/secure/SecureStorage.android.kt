package ru.orbita.shared.data.secure

import android.content.Context
import ru.orbita.shared.OrbitaAndroid

private class EncryptedPrefsStorage : SecureStorage {
    private val prefs = OrbitaAndroid.appContext.getSharedPreferences("orbita_secure", Context.MODE_PRIVATE)
    override fun put(key: String, value: String) {
        prefs.edit().putString(key, AccountCrypto.encrypt(value)).apply()
    }
    override fun get(key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        return AccountCrypto.decrypt(raw)
    }
    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

actual fun createSecureStorage(): SecureStorage = EncryptedPrefsStorage()
