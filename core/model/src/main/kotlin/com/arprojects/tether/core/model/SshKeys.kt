package com.arprojects.tether.core.model

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.MessageDigest
import java.util.Base64

private const val ED25519_TYPE = "ssh-ed25519"

/** Key publik server. [encoded] adalah blob SSH dalam base64, sama seperti isi `known_hosts`. */
data class HostKey(val type: String, val encoded: String) {
    /** Format yang sama dengan keluaran `ssh-keygen -l`. */
    val fingerprint: String
        get() {
            val digest = MessageDigest.getInstance("SHA-256").digest(Base64.getDecoder().decode(encoded))
            return "SHA256:" + Base64.getEncoder().withoutPadding().encodeToString(digest)
        }
}

/** Sengaja bukan data class agar [privateSeed] tidak ikut tercetak lewat `toString`. */
class SshKeyPair(val privateSeed: ByteArray, val publicKey: ByteArray) {

    /** Bentuk yang dipakai di `authorized_keys`, tanpa opsi dan komentar. */
    val openSshPublicKey: String
        get() {
            val blob = ByteArrayOutputStream()
            DataOutputStream(blob).run {
                val type = ED25519_TYPE.toByteArray()
                writeInt(type.size)
                write(type)
                writeInt(publicKey.size)
                write(publicKey)
            }
            return "$ED25519_TYPE ${Base64.getEncoder().encodeToString(blob.toByteArray())}"
        }
}
