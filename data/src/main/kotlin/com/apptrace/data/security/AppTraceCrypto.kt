package com.apptrace.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and decrypts AppTrace's private persisted files (index JSONs & HTTP bodies)
 * at rest using **Android Keystore AES-256-GCM**.
 *
 * File format (when encrypted):
 * `[6-byte magic "ATENC1"][12-byte GCM IV][AES-GCM ciphertext + 128-bit auth tag]`
 *
 * - Legacy plaintext files without the `ATENC1` header are read transparently and
 *   upgraded to encrypted storage on the next write.
 * - On JVM unit tests (where `AndroidKeyStore` is unavailable), reads/writes fall back
 *   safely to UTF-8 bytes without crashing.
 */
internal object AppTraceCrypto {
    private const val TAG = "AppTraceCrypto"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "apptrace_storage_aes256_gcm"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private val MAGIC = byteArrayOf(
        'A'.code.toByte(),
        'T'.code.toByte(),
        'E'.code.toByte(),
        'N'.code.toByte(),
        'C'.code.toByte(),
        '1'.code.toByte(),
    )

    @Volatile
    private var cachedKey: SecretKey? = null

    @Volatile
    private var keystoreUnavailable = false

    private val secureRandom = SecureRandom()

    fun writeTextEncryptedAtomically(file: File, content: String) {
        val plainBytes = content.toByteArray(Charsets.UTF_8)
        val payload = encryptOrPlain(plainBytes)
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeBytes(array = payload)
        if (!tmp.renameTo(file)) {
            file.writeBytes(array = payload)
            tmp.delete()
        }
    }

    fun readTextDecrypted(file: File): String {
        val raw = file.readBytes()
        if (!hasMagicHeader(bytes = raw)) {
            return raw.toString(Charsets.UTF_8)
        }
        val key = getOrCreateKey() ?: return ""
        val ivStart = MAGIC.size
        val ctStart = ivStart + GCM_IV_BYTES
        if (raw.size <= ctStart) return ""
        val iv = raw.copyOfRange(ivStart, ctStart)
        val cipherBytes = raw.copyOfRange(ctStart, raw.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherBytes).toString(Charsets.UTF_8)
    }

    private fun encryptOrPlain(plainBytes: ByteArray): ByteArray {
        val key = getOrCreateKey() ?: return plainBytes
        return runCatching {
            val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val encrypted = cipher.doFinal(plainBytes)
            ByteArray(MAGIC.size + iv.size + encrypted.size).apply {
                System.arraycopy(MAGIC, 0, this, 0, MAGIC.size)
                System.arraycopy(iv, 0, this, MAGIC.size, iv.size)
                System.arraycopy(encrypted, 0, this, MAGIC.size + iv.size, encrypted.size)
            }
        }.onFailure { err ->
            Log.w(TAG, "Encryption failed; writing plaintext fallback: ${err.message}")
        }.getOrDefault(plainBytes)
    }

    private fun hasMagicHeader(bytes: ByteArray): Boolean {
        if (bytes.size < MAGIC.size) return false
        for (i in MAGIC.indices) {
            if (bytes[i] != MAGIC[i]) return false
        }
        return true
    }

    private fun getOrCreateKey(): SecretKey? {
        cachedKey?.let { return it }
        if (keystoreUnavailable) return null
        return synchronized(this) {
            cachedKey?.let { return@synchronized it }
            if (keystoreUnavailable) return@synchronized null
            runCatching {
                val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
                val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
                if (existing != null) {
                    cachedKey = existing
                    return@runCatching existing
                }
                val generator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    KEYSTORE_PROVIDER,
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(false)
                    .build()
                generator.init(spec)
                generator.generateKey().also { cachedKey = it }
            }.onFailure {
                // Expected in non-Android JVM unit tests where AndroidKeyStore is absent.
                keystoreUnavailable = true
            }.getOrNull()
        }
    }
}
