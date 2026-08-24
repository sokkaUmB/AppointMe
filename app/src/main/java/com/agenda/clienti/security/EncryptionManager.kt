package com.agenda.clienti.security

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class EncryptionManager {
    companion object {
        private const val AES_MODE = "AES/GCM/NoPadding"
        private const val TAG_LENGTH_BITS = 128
        private const val IV_LENGTH_BYTES = 12
        private const val PBKDF2_ITERATIONS = 100000
        private const val KEY_LENGTH_BITS = 256
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun deriveKeyFromPassphrase(passphrase: String, salt: ByteArray): ByteArray {
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = javax.crypto.spec.PBEKeySpec(
            passphrase.toCharArray(),
            salt,
            PBKDF2_ITERATIONS,
            KEY_LENGTH_BITS
        )
        val secretKey = factory.generateSecret(spec)
        return secretKey.encoded
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun encrypt(data: ByteArray, key: ByteArray): EncryptedData {
        val cipher = Cipher.getInstance(AES_MODE)
        val secretKey = SecretKeySpec(key, "AES")
        val iv = ByteArray(IV_LENGTH_BYTES)
        SecureRandom().nextBytes(iv)

        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val cipherText = cipher.doFinal(data)

        return EncryptedData(
            iv = Base64.encode(iv),
            cipherText = Base64.encode(cipherText)
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun decrypt(encryptedData: EncryptedData, key: ByteArray): ByteArray? {
        return try {
            val cipher = Cipher.getInstance(AES_MODE)
            val secretKey = SecretKeySpec(key, "AES")
            val iv = Base64.decode(encryptedData.iv)
            val cipherText = Base64.decode(encryptedData.cipherText)

            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            cipher.doFinal(cipherText)
        } catch (e: Exception) {
            null
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun generateSalt(): ByteArray {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return salt
    }

    data class EncryptedData(
        val iv: String,
        val cipherText: String
    )
}
