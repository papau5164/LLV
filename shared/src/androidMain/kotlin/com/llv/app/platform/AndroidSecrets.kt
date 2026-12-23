package com.llv.app.platform

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 機密資料：以 Android Keystore 內的 AES-256 金鑰加密（GCM），密文存 SharedPreferences。
 * Keystore 金鑰無法匯出，因此密文即使隨系統備份搬到別的裝置也解不開（[get] 回傳 null）。
 */
internal class AndroidSecrets(context: Context) : SecretStore {
    private val prefs = context.getSharedPreferences("llv_secrets", Context.MODE_PRIVATE)

    override fun get(name: String): String? {
        val data = prefs.getString(name, null) ?: return null
        return runCatching {
            val bytes = Base64.decode(data, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, existingKey() ?: return null, GCMParameterSpec(128, bytes, 0, IV_SIZE))
            cipher.updateAAD(name.toByteArray())
            cipher.doFinal(bytes, IV_SIZE, bytes.size - IV_SIZE).toString(Charsets.UTF_8)
        }.getOrElse {
            logError(TAG, "decrypt failed: ${it::class.simpleName}")
            null
        }
    }

    override fun put(name: String, value: String): Boolean = runCatching {
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, existingKey() ?: createKey())
        cipher.updateAAD(name.toByteArray())
        val data = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        check(cipher.iv.size == IV_SIZE)
        prefs.edit().putString(name, Base64.encodeToString(data, Base64.NO_WRAP)).commit()
    }.getOrElse {
        logError(TAG, "encrypt failed: ${it::class.simpleName}")
        false
    }

    override fun remove(name: String) = prefs.edit().remove(name).apply()

    private fun existingKey(): SecretKey? =
        KeyStore.getInstance(STORE).apply { load(null) }.getKey(ALIAS, null) as? SecretKey

    private fun createKey(): SecretKey = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE).run {
        init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        generateKey()
    }

    private companion object {
        const val TAG = "LLV/Secrets"
        const val STORE = "AndroidKeyStore"
        const val ALIAS = "llv-secrets"
        const val TRANSFORM = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
    }
}
