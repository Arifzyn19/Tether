package com.arprojects.tether.core.data

import com.arprojects.tether.core.model.SshKeyPair
import java.io.File
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters

/**
 * Seed Ed25519 disimpan terenkripsi, bukan dibuat di Keystore, karena Keystore baru mendukung Ed25519
 * sejak Android 13.
 */
internal class EncryptedSshKeyStore(file: File) : SshKeyStore {

    private val file = EncryptedFile(file, alias = "tether_ssh_key_wrapper")
    private val mutex = Mutex()

    override suspend fun load(): SshKeyPair? = locked { file.read()?.let(::keyPairOf) }

    override suspend fun getOrCreate(): SshKeyPair = locked {
        val seed = file.read() ?: Ed25519PrivateKeyParameters(SecureRandom()).encoded.also(file::write)
        keyPairOf(seed)
    }

    override suspend fun delete() = locked { file.delete() }

    private suspend fun <T> locked(block: () -> T): T = mutex.withLock { withContext(Dispatchers.IO) { block() } }

    private fun keyPairOf(seed: ByteArray) =
        SshKeyPair(privateSeed = seed, publicKey = Ed25519PrivateKeyParameters(seed).generatePublicKey().encoded)
}
