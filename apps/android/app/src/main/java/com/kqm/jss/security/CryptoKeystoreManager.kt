package com.kqm.jss.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CryptoKeystoreManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val KEYSTORE_ALIAS = "jss_kqm_master_aes_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "jss_secure_vault"
        private const val KEY_INSTALL_SECRET = "install_secret_enc"
        private const val KEY_ACCESS_TOKEN = "access_token_enc"
        private const val KEY_REFRESH_TOKEN = "refresh_token_enc"
    }

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun encryptBytes(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain)
        return byteArrayOf(iv.size.toByte()) + iv + cipherText
    }

    fun decryptBytes(payload: ByteArray): ByteArray {
        val ivLen = payload[0].toInt() and 0xFF
        val iv = payload.copyOfRange(1, 1 + ivLen)
        val cipherText = payload.copyOfRange(1 + ivLen, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherText)
    }

    fun getOrCreateInstallationSecret(): String {
        val existing = readEncryptedString(KEY_INSTALL_SECRET)
        if (!existing.isNullOrBlank()) return existing
        val fresh = UUID.randomUUID().toString() + "-" + UUID.randomUUID().toString()
        writeEncryptedString(KEY_INSTALL_SECRET, fresh)
        return fresh
    }

    fun saveTokens(accessToken: String, refreshToken: String) {
        writeEncryptedString(KEY_ACCESS_TOKEN, accessToken)
        writeEncryptedString(KEY_REFRESH_TOKEN, refreshToken)
    }

    fun getAccessToken(): String? = readEncryptedString(KEY_ACCESS_TOKEN)

    fun getRefreshToken(): String? = readEncryptedString(KEY_REFRESH_TOKEN)

    fun clearSessionAndBooks() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .apply()
        File(context.filesDir, "protected_books").deleteRecursively()
        context.cacheDir.listFiles { file ->
            file.isFile && file.name.startsWith("render_") && file.extension == "pdf"
        }?.forEach { it.delete() }
    }

    fun saveEncryptedBook(bookId: String, plainBytes: ByteArray): File {
        val dir = File(context.filesDir, "protected_books").apply { mkdirs() }
        val file = File(dir, "$bookId.kqm")
        file.writeBytes(encryptBytes(plainBytes))
        return file
    }

    fun readEncryptedBook(bookId: String): ByteArray? {
        val file = File(File(context.filesDir, "protected_books"), "$bookId.kqm")
        if (!file.exists()) return null
        return decryptBytes(file.readBytes())
    }

    private fun writeEncryptedString(key: String, value: String) {
        val enc = encryptBytes(value.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(key, Base64.encodeToString(enc, Base64.NO_WRAP)).apply()
    }

    private fun readEncryptedString(key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        return try {
            val bytes = Base64.decode(raw, Base64.NO_WRAP)
            String(decryptBytes(bytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
