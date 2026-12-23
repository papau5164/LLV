@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.llv.app.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/** 機密資料：iOS Keychain；只能在這台裝置解鎖時讀取，不會隨備份或 iCloud 搬到別的裝置。 */
internal class IosSecrets : SecretStore {

    override fun get(name: String): String? = memScoped {
        query(name) { q ->
            CFDictionaryAddValue(q, kSecReturnData, kCFBooleanTrue)
            val out = alloc<CFTypeRefVar>()
            if (SecItemCopyMatching(q, out.ptr) != errSecSuccess) return@query null
            val data = CFBridgingRelease(out.value) as? NSData ?: return@query null
            NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
        }
    }

    override fun put(name: String, value: String): Boolean {
        remove(name)
        @Suppress("CAST_NEVER_SUCCEEDS")
        val data = CFBridgingRetain((value as NSString).dataUsingEncoding(NSUTF8StringEncoding))
        return try {
            query(name) { q ->
                CFDictionaryAddValue(q, kSecValueData, data)
                CFDictionaryAddValue(q, kSecAttrAccessible, kSecAttrAccessibleWhenUnlockedThisDeviceOnly)
                val status = SecItemAdd(q, null)
                if (status != errSecSuccess) logError("LLV/Secrets", "keychain add failed: $status")
                status == errSecSuccess
            }
        } finally {
            CFRelease(data)
        }
    }

    override fun remove(name: String) {
        query(name) { SecItemDelete(it) }
    }

    /** 建立查詢字典；字典會自行 retain 內容，用完全部釋放。 */
    private inline fun <T> query(name: String, block: (CFMutableDictionaryRef?) -> T): T {
        val service = CFBridgingRetain("com.llv.app")
        val account = CFBridgingRetain(name)
        val q = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        CFDictionaryAddValue(q, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(q, kSecAttrService, service)
        CFDictionaryAddValue(q, kSecAttrAccount, account)
        try {
            return block(q)
        } finally {
            CFRelease(q)
            CFRelease(account)
            CFRelease(service)
        }
    }
}
