@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package ru.orbita.shared.data.secure

import kotlinx.cinterop.CFTypeRefVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

private const val KEYCHAIN_SERVICE = "ru.orbdiary.ios.orbita"

private fun cfString(value: String): CFTypeRef? =
    CFStringCreateWithCString(null, value, kCFStringEncodingUTF8)

private fun ByteArray.toCFData(): CFTypeRef? {
    if (isEmpty()) return CFDataCreate(null, null, 0)
    return usePinned { pinned ->
        CFDataCreate(null, pinned.addressOf(0).reinterpret(), size.toLong())
    }
}

private class KeychainSecureStorage : SecureStorage {
    private fun newDictionary() = CFDictionaryCreateMutable(
        null,
        0,
        kCFTypeDictionaryKeyCallBacks.ptr,
        kCFTypeDictionaryValueCallBacks.ptr,
    )

    private fun add(dict: CFMutableDictionaryRef?, key: Any?, value: CFTypeRef?) {
        if (dict != null && value != null) {
            CFDictionaryAddValue(dict, key as CFTypeRef?, value)
        }
    }

    private fun baseQuery(key: String): CFMutableDictionaryRef? {
        val query = newDictionary()
        add(query, kSecClass, kSecClassGenericPassword)
        cfString(KEYCHAIN_SERVICE)?.let { add(query, kSecAttrService, it); CFRelease(it) }
        cfString(key)?.let { add(query, kSecAttrAccount, it); CFRelease(it) }
        return query
    }

    override fun put(key: String, value: String) {
        val query = baseQuery(key) ?: return
        SecItemDelete(query)
        CFRelease(query)

        val attrs = baseQuery(key) ?: return
        val data = value.encodeToByteArray().toCFData()
        add(attrs, kSecValueData, data)
        add(attrs, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
        SecItemAdd(attrs, null)
        if (data != null) CFRelease(data)
        CFRelease(attrs)
    }

    override fun get(key: String): String? {
        val query = baseQuery(key) ?: return null
        add(query, kSecReturnData, kCFBooleanTrue)
        add(query, kSecMatchLimit, kSecMatchLimitOne)
        return memScoped {
            val out = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, out.ptr)
            CFRelease(query)
            if (status != errSecSuccess) return@memScoped null
            val raw = out.value ?: return@memScoped null
            val data = raw.reinterpret<platform.CoreFoundation.__CFData>()
            val length = CFDataGetLength(data).toInt()
            val bytes = if (length > 0) {
                CFDataGetBytePtr(data)?.reinterpret<kotlinx.cinterop.ByteVar>()?.readBytes(length)
            } else ByteArray(0)
            CFRelease(raw)
            bytes?.decodeToString()
        }
    }

    override fun remove(key: String) {
        val query = baseQuery(key) ?: return
        SecItemDelete(query)
        CFRelease(query)
    }
}

actual fun createSecureStorage(): SecureStorage = KeychainSecureStorage()
