package com.arprojects.tether.core.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import com.arprojects.tether.core.model.SshKeyPair
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters

private const val KEYSTORE = "AndroidKeyStore"
private const val WRAPPING_KEY_ALIAS = "tether_ssh_key_wrapper"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val IV_BYTES = 12
private const val TAG_BITS = 128

/**
 * Seed Ed25519 disimpan terenkripsi, bukan dibuat di Keystore, karena Keystore baru mendukung Ed25519
 * sejak Android 13.
 */
internal class EncryptedSshKeyStore(file: File) : SshKeyStore {

    private val file = AtomicFile(file)
    private val mutex = Mutex()

    override suspend fun load(): SshKeyPair? = locked { read() }

    override suspend fun getOrCreate(): SshKeyPair = locked { read() ?: create() }

    override suspend fun delete() = locked {
        file.delete()
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.deleteEntry(WRAPPING_KEY_ALIAS)
    }

    private suspend fun <T> locked(block: () -> T): T = mutex.withLock { withContext(Dispatchers.IO) { block() } }

    private fun read(): SshKeyPair? = try {
        val wrappingKey = existingWrappingKey()
        if (wrappingKey == null || !file.baseFile.exists()) {
            null
        } else {
            val stored = file.readFully()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(TAG_BITS, stored, 0, IV_BYTES))
            keyPairOf(cipher.doFinal(stored, IV_BYTES, stored.size - IV_BYTES))
        }
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        // File terpotong, misalnya lebih pendek dari IV.
        null
    }

    private fun create(): SshKeyPair {
        val seed = Ed25519PrivateKeyParameters(SecureRandom()).encoded
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, existingWrappingKey() ?: createWrappingKey())
        val encrypted = cipher.doFinal(seed)
        write(cipher.iv + encrypted)
        return keyPairOf(seed)
    }

    private fun write(bytes: ByteArray) {
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: IOException) {
            file.failWrite(stream)
            throw e
        }
    }

    private fun keyPairOf(seed: ByteArray) =
        SshKeyPair(privateSeed = seed, publicKey = Ed25519PrivateKeyParameters(seed).generatePublicKey().encoded)

    private fun existingWrappingKey(): SecretKey? =
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.getKey(WRAPPING_KEY_ALIAS, null) as? SecretKey

    private fun createWrappingKey(): SecretKey {
        val spec = KeyGenParameterSpec.Builder(
            WRAPPING_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }
}
