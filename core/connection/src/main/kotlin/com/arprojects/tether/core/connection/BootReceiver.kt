package com.arprojects.tether.core.connection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.arprojects.tether.core.data.AutoStartStore
import com.arprojects.tether.core.data.ConnectionLog
import com.arprojects.tether.core.data.VpsStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Menyambung sendiri setelah HP menyala, hanya jika user mengaktifkannya. */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    internal lateinit var controller: ConnectionController

    @Inject
    internal lateinit var autoStart: AutoStartStore

    @Inject
    internal lateinit var vpsStore: VpsStore

    @Inject
    internal lateinit var log: ConnectionLog

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (autoStart.isEnabled.first() && vpsStore.profile.first()?.isVerified == true) {
                    log.add(context.getString(R.string.connection_log_boot))
                    controller.connect()
                }
            } finally {
                pending.finish()
            }
        }
    }
}
