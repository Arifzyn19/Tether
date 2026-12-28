package com.arprojects.tether.core.adb

import java.io.DataInputStream
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.PublicKey
import java.util.concurrent.CopyOnWriteArrayList
import javax.crypto.Cipher
import kotlin.concurrent.thread

private const val CNXN = 0x4e584e43
private const val AUTH = 0x48545541
private const val OPEN = 0x4e45504f
private const val AUTH_TOKEN = 1
private const val AUTH_SIGNATURE = 2

/** Sisi server protokol ADB secukupnya: autentikasi key, lalu layanan `tcpip:` dan `usb:`. */
internal class FakeAdbd(
    private val trustedKey: PublicKey?,
    private val tcpPort: Int,
    private val obeys: Boolean = true,
    private val onShell: (String) -> Unit = {},
) : AutoCloseable {
    val requests = CopyOnWriteArrayList<String>()
    private val main = listen(0)
    private var tcp: ServerSocket? = null
    val port: Int get() = main.localPort

    fun startTcp() {
        tcp = listen(tcpPort)
    }

    override fun close() {
        main.close()
        tcp?.close()
    }

    private fun listen(port: Int): ServerSocket {
        val server = ServerSocket(port, 10, InetAddress.getByName("127.0.0.1"))
        thread(isDaemon = true) {
            try {
                while (true) {
                    val client = server.accept()
                    thread(isDaemon = true) { serve(client) }
                }
            } catch (_: IOException) {
                // Server ditutup.
            }
        }
        return server
    }

    private fun serve(socket: Socket) = try {
        socket.use {
            val input = DataInputStream(it.getInputStream())
            val token = ByteArray(20) { index -> index.toByte() }
            while (true) {
                val (command, arg0, payload) = input.readMessage()
                when (command) {
                    CNXN -> it.send(AUTH, AUTH_TOKEN, 0, token)

                    AUTH -> if (arg0 == AUTH_SIGNATURE && isSignedByTrustedKey(payload, token)) {
                        it.send(CNXN, 0x01000001, 256 * 1024, "device::".toByteArray())
                    } else {
                        it.send(AUTH, AUTH_TOKEN, 0, token)
                    }

                    // Seperti adbd asli saat restart: koneksi putus tanpa balasan.
                    OPEN -> {
                        handle(String(payload).trimEnd('\u0000'))
                        return@use
                    }
                }
            }
        }
    } catch (_: IOException) {
        // Klien pergi, misalnya saat hanya memeriksa port.
    }

    private fun handle(service: String) {
        requests += service
        if (!obeys) return
        when {
            service.startsWith("shell:") -> onShell(service.removePrefix("shell:"))
            service == "usb:" -> tcp?.close()
            else -> startTcp()
        }
    }

    private fun isSignedByTrustedKey(signature: ByteArray, token: ByteArray): Boolean {
        val key = trustedKey ?: return false
        val decrypted = Cipher.getInstance("RSA/ECB/PKCS1Padding").run {
            init(Cipher.DECRYPT_MODE, key)
            runCatching { doFinal(signature) }.getOrNull()
        }
        return decrypted != null && decrypted.takeLast(token.size) == token.toList()
    }
}

private fun DataInputStream.readMessage(): Triple<Int, Int, ByteArray> {
    val header = ByteBuffer.wrap(ByteArray(24).also(::readFully)).order(ByteOrder.LITTLE_ENDIAN)
    val payload = ByteArray(header.getInt(12)).also(::readFully)
    return Triple(header.getInt(0), header.getInt(4), payload)
}

private fun Socket.send(command: Int, arg0: Int, arg1: Int, payload: ByteArray) {
    val message = ByteBuffer.allocate(24 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        .putInt(command).putInt(arg0).putInt(arg1).putInt(payload.size)
        .putInt(payload.sumOf { it.toInt() and 0xff }).putInt(command.inv())
        .put(payload)
    getOutputStream().run {
        write(message.array())
        flush()
    }
}
