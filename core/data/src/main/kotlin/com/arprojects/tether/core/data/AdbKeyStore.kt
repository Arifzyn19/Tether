package com.arprojects.tether.core.data

import java.io.File
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateCrtKey
import java.security.spec.PKCS8EncodedKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Key yang dipakai Tether untuk ADB di HP ini sendiri. Tidak pernah dikirim ke VPS. */
interface AdbKeyStore {
    suspend fun getOrCreate(): RSAPrivateCrtKey
}

/** ADB hanya mengenal RSA 2048, dan menandatangani tanpa padding, yang tidak diizinkan Android Keystore. */
internal class EncryptedAdbKeyStore(file: File) : AdbKeyStore {

    private val file = EncryptedFile(file, alias = "tether_adb_key_wrapper")
    private val mutex = Mutex()

    override suspend fun getOrCreate(): RSAPrivateCrtKey = mutex.withLock {
        withContext(Dispatchers.IO) {
            val encoded = file.read() ?: generate().also(file::write)
            KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(encoded)) as RSAPrivateCrtKey
        }
    }

    private fun generate(): ByteArray =
        KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair().private.encoded
}
