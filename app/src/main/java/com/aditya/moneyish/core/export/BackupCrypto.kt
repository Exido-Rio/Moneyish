package com.aditya.moneyish.core.export

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Handles AES-256-GCM authenticated encryption/decryption for local backups.
 * Uses the hardware-backed AndroidKeyStore and fails closed on Android if Keystore is unavailable.
 */
object BackupCrypto {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "moneyish_backup_master_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val GCM_TAG_BYTES = GCM_TAG_BITS / 8
    val MAGIC_HEADER = "MBAK".toByteArray(Charsets.US_ASCII)
    val MIN_ENCRYPTED_BYTES = MAGIC_HEADER.size + GCM_IV_BYTES + GCM_TAG_BYTES

    /**
     * Optional override used strictly by JVM unit tests where AndroidKeyStore is unavailable.
     */
    @Volatile
    internal var testKeyProvider: (() -> SecretKey)? = null

    /**
     * Encrypts the plaintext bytes with AES-256-GCM.
     * Output format: 4-byte MAGIC ("MBAK") + 12-byte IV + ciphertext (with 16-byte auth tag).
     */
    fun encrypt(plainBytes: ByteArray): ByteArray {
        val key = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainBytes)
        return MAGIC_HEADER + iv + ciphertext
    }

    /**
     * Decrypts the payload if it begins with the MAGIC header ("MBAK").
     * If the payload is already unencrypted (e.g. standard JSON text), returns it as-is.
     */
    fun decrypt(payload: ByteArray): ByteArray {
        if (!isEncrypted(payload)) {
            return payload
        }
        val headerLen = MAGIC_HEADER.size
        val iv = payload.copyOfRange(headerLen, headerLen + GCM_IV_BYTES)
        val body = payload.copyOfRange(headerLen + GCM_IV_BYTES, payload.size)
        val key = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(body)
    }

    fun isEncrypted(payload: ByteArray): Boolean {
        if (payload.size < MIN_ENCRYPTED_BYTES) return false
        for (i in MAGIC_HEADER.indices) {
            if (payload[i] != MAGIC_HEADER[i]) return false
        }
        return true
    }

    private fun getOrCreateSecretKey(): SecretKey {
        testKeyProvider?.let { return it.invoke() }

        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return (keyStore.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            generator.generateKey()
        }
    }
}

