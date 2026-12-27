package com.arprojects.tether.core.tunnel

import com.arprojects.tether.core.model.HostKey
import com.arprojects.tether.core.model.SshKeyPair
import com.arprojects.tether.core.model.TunnelError
import com.arprojects.tether.core.model.VpsConfig
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.KeyPair
import java.security.Security
import javax.net.SocketFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import net.schmizz.keepalive.KeepAliveProvider
import net.schmizz.keepalive.KeepAliveRunner
import net.schmizz.sshj.DefaultConfig
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.common.Ed25519KeyFactory
import net.schmizz.sshj.common.SSHRuntimeException
import net.schmizz.sshj.connection.ConnectionException
import net.schmizz.sshj.connection.channel.forwarded.RemotePortForwarder
import net.schmizz.sshj.transport.DisconnectListener
import net.schmizz.sshj.userauth.UserAuthException
import org.bouncycastle.jce.provider.BouncyCastleProvider

private const val LOOPBACK = "127.0.0.1"
private const val TIMEOUT_MILLIS = 15_000
private const val KEEP_ALIVE_SECONDS = 30
private const val MAX_MISSED_KEEP_ALIVES = 2

internal class SshjTunnelClient(private val phonePort: Int) : TunnelClient {

    init {
        installFullBouncyCastle()
    }

    override suspend fun withTunnel(
        config: VpsConfig,
        keyPair: SshKeyPair,
        approvedHostKey: HostKey?,
        block: suspend () -> Unit,
    ): TunnelError? = withContext(Dispatchers.IO) {
        val socket = Socket()
        // Panggilan sshj memblokir thread dan tidak mengenal coroutine. Menutup socket membuatnya langsung kembali.
        val closeOnCancel = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                socket.close()
            }
        }
        val verifier = PinnedHostKeyVerifier(approvedHostKey)
        val disconnected = CompletableDeferred<Unit>()
        val ssh = createClient(socket, verifier)
        ssh.transport.disconnectListener = DisconnectListener { _, _ -> disconnected.complete(Unit) }
        try {
            ssh.connect(config.host, config.sshPort)
            ssh.authPublickey(config.username, ssh.loadKeys(keyPair.toJcaKeyPair()))
            val isBound = ssh.bindLoopback(config.remotePort)
            ensureActive()
            if (!isBound) {
                TunnelError.RemotePortBusy(config.remotePort)
            } else {
                val work = async { block() }
                select {
                    disconnected.onAwait { TunnelError.ConnectionLost }
                    work.onAwait { null }
                }.also { work.cancel() }
            }
        } catch (e: IOException) {
            ensureActive()
            verifier.rejection ?: e.toTunnelError()
        } catch (_: SSHRuntimeException) {
            ensureActive()
            verifier.rejection ?: TunnelError.ConnectionLost
        } finally {
            ssh.closeQuietly()
            closeOnCancel.cancel()
        }
    }

    private fun createClient(socket: Socket, verifier: PinnedHostKeyVerifier): SSHClient {
        val sshConfig = DefaultConfig().apply { keepAliveProvider = KeepAliveProvider.KEEP_ALIVE }
        return SSHClient(sshConfig).apply {
            connectTimeout = TIMEOUT_MILLIS
            timeout = TIMEOUT_MILLIS
            setSocketFactory(SingleSocketFactory(socket))
            addHostKeyVerifier(verifier)
            (connection.keepAlive as KeepAliveRunner).run {
                keepAliveInterval = KEEP_ALIVE_SECONDS
                maxAliveCount = MAX_MISSED_KEEP_ALIVES
            }
        }
    }

    private fun SSHClient.bindLoopback(remotePort: Int): Boolean = try {
        remotePortForwarder.bind(
            RemotePortForwarder.Forward(LOOPBACK, remotePort),
            LocalServiceForwarder(InetSocketAddress(LOOPBACK, phonePort)),
        )
        true
    } catch (e: ConnectionException) {
        // Penolakan bind tidak memutus sesi, sedangkan koneksi yang mati di tengah bind memutusnya.
        if (!transport.isRunning) throw e
        false
    }
}

private class SingleSocketFactory(private val socket: Socket) : SocketFactory() {
    override fun createSocket(): Socket = socket
    override fun createSocket(host: String, port: Int) = unsupported()
    override fun createSocket(host: String, port: Int, local: InetAddress, localPort: Int) = unsupported()
    override fun createSocket(host: InetAddress, port: Int) = unsupported()
    override fun createSocket(host: InetAddress, port: Int, local: InetAddress, localPort: Int) =
        unsupported()

    private fun unsupported(): Socket = throw UnsupportedOperationException()
}

private fun IOException.toTunnelError(): TunnelError = when {
    this is UnknownHostException -> TunnelError.HostNotFound
    this is UserAuthException && cause == null -> TunnelError.KeyRejected
    this is SocketException || this is SocketTimeoutException -> TunnelError.HostUnreachable
    else -> TunnelError.ConnectionLost
}

private fun SshKeyPair.toJcaKeyPair() =
    KeyPair(Ed25519KeyFactory.getPublicKey(publicKey), Ed25519KeyFactory.getPrivateKey(privateSeed))

private fun SSHClient.closeQuietly() {
    try {
        disconnect()
    } catch (_: IOException) {
        // Koneksi memang sudah mati.
    }
}

/**
 * sshj mencari provider lewat nama "BC", dan di Android nama itu dipakai BouncyCastle bawaan yang tidak punya
 * Ed25519 dan X25519.
 */
private fun installFullBouncyCastle() {
    val name = BouncyCastleProvider.PROVIDER_NAME
    if (Security.getProvider(name) is BouncyCastleProvider) return
    Security.removeProvider(name)
    Security.addProvider(BouncyCastleProvider())
}
