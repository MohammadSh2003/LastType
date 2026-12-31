package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class EncryptionException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

data class EncryptionError(
    val timestamp: Long,
    val detail: String? = null,
)

interface TextCipher {
    fun encrypt(plainText: String): Result<String>
    fun decrypt(storedValue: String): Result<String>
}

/**
 * Encrypts and decrypts locally stored draft text and titles using an AES-256-GCM key
 * held exclusively in the hardware-backed AndroidKeyStore.
 *
 * Stored format: "enc:v1:<base64_iv>:<base64_ciphertext_with_tag>"
 * Never falls back to storing raw plaintext when encryption fails.
 */
object DraftCipher : TextCipher {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "lasttype_draft_aes256_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    internal const val PREFIX = "enc:v1:"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    override fun encrypt(plainText: String): Result<String> {
        if (plainText.isEmpty()) return Result.success("")
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val ivEncoded = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataEncoded = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            Result.success("$PREFIX$ivEncoded:$dataEncoded")
        } catch (t: Throwable) {
            Result.failure(EncryptionException("Encryption failed", t))
        }
    }

    override fun decrypt(storedValue: String): Result<String> {
        if (!storedValue.startsWith(PREFIX)) return Result.success(storedValue)
        return try {
            val payload = storedValue.removePrefix(PREFIX)
            val separatorIndex = payload.indexOf(':')
            if (separatorIndex <= 0) {
                return Result.failure(EncryptionException("Malformed encrypted payload"))
            }
            val iv = Base64.decode(payload.substring(0, separatorIndex), Base64.NO_WRAP)
            val ciphertext = Base64.decode(payload.substring(separatorIndex + 1), Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            Result.success(String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8))
        } catch (t: Throwable) {
            Result.failure(EncryptionException("Decryption failed", t))
        }
    }
}
