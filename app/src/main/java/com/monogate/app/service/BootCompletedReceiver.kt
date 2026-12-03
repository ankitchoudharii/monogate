package com.monogate.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.monogate.app.MonoGateApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val app = context.applicationContext as? MonoGateApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val state = withTimeoutOrNull(3_000L) {
                    app.container.preferencesRepository.stateFlow.first { it.isLoaded }
                }
                if (state != null) {
                    AppMonitorService.syncServiceState(context.applicationContext, state)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
