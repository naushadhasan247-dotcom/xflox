package com.arshfaris.xflox.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object VaultCryptoHelper {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "xflox_vault_master_key"
    private const val AES_GCM_MODE = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private val secureRandom = SecureRandom()

    fun normalizePin(raw: String): String =
        raw.filter { it.isDigit() }.trim()

    fun normalizeVoicePhrase(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun normalizeSecurityAnswer(raw: String): String =
        raw.trim()
            .lowercase()
            .replace(Regex("\\s+"), " ")

    fun hashSecret(normalizedValue: String): Pair<String, String> {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = computeSaltedHash(normalizedValue, salt)
        return saltB64 to hashB64
    }

    fun verifySecret(normalizedInput: String, saltB64: String, expectedHashB64: String): Boolean {
        if (normalizedInput.isBlank() || saltB64.isBlank() || expectedHashB64.isBlank()) return false
        return try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val actualBytes = Base64.decode(computeSaltedHash(normalizedInput, salt), Base64.NO_WRAP)
            val expectedBytes = Base64.decode(expectedHashB64, Base64.NO_WRAP)
            MessageDigest.isEqual(actualBytes, expectedBytes)
        } catch (_: Exception) {
            false
        }
    }

    private fun computeSaltedHash(normalizedValue: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(normalizedValue.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(digest.digest(), Base64.NO_WRAP)
    }

    fun encryptBlob(plainJson: String, scopeUid: String): String {
        val key = getOrCreateSecretKey(scopeUid)
        val cipher = Cipher.getInstance(AES_GCM_MODE)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$ivB64:$ctB64"
    }

    fun decryptBlob(encoded: String, scopeUid: String): String? {
        val parts = encoded.split(":", limit = 2)
        if (parts.size != 2) return null
        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            if (iv.size != GCM_IV_BYTES) return null
            val key = getOrCreateSecretKey(scopeUid)
            val cipher = Cipher.getInstance(AES_GCM_MODE)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrCreateSecretKey(scopeUid: String): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        } catch (_: Exception) {
            // Fallback only for JVM/Robolectric test environments lacking AndroidKeyStore provider
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("xflox_test_scope_$scopeUid".toByteArray(StandardCharsets.UTF_8))
            SecretKeySpec(digest, "AES")
        }
    }
}
