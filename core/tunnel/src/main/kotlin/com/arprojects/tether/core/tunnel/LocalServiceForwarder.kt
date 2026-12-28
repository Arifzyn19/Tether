package com.arprojects.tether.core.tunnel

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import net.schmizz.sshj.common.IOUtils
import net.schmizz.sshj.common.StreamCopier
import net.schmizz.sshj.connection.channel.Channel
import net.schmizz.sshj.connection.channel.SocketStreamCopyMonitor
import net.schmizz.sshj.connection.channel.forwarded.ConnectListener

private const val MONITOR_SECONDS = 5

/**
 * Meneruskan channel dari VPS ke layanan di HP.
 *
 * Penolakan channel dari sshj tidak menyertakan language tag, dan OpenSSH memutus seluruh sesi karenanya. Jadi saat
 * layanan di HP mati, channel diterima lalu langsung ditutup.
 */
internal class LocalServiceForwarder(private val service: InetSocketAddress) : ConnectListener {

    override fun gotConnect(channel: Channel.Forwarded) {
        val socket = Socket()
        try {
            socket.connect(service)
        } catch (_: IOException) {
            socket.close()
            channel.confirm()
            channel.close()
            return
        }
        // adb memakai banyak paket kecil bolak-balik.
        socket.tcpNoDelay = true
        channel.confirm()
        val toVps = StreamCopier(socket.getInputStream(), channel.outputStream, channel.loggerFactory)
            .bufSize(channel.remoteMaxPacketSize)
            .spawnDaemon("tether-to-vps")
        val toPhone = StreamCopier(
            channel.inputStream,
            IOUtils.halfCloseOnCloseOutputStream(socket),
            channel.loggerFactory,
        )
            .bufSize(channel.localMaxPacketSize)
            .spawnDaemon("tether-to-phone")
        SocketStreamCopyMonitor.monitor(MONITOR_SECONDS, TimeUnit.SECONDS, toPhone, toVps, channel, socket)
    }
}
