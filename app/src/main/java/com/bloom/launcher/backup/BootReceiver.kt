package com.bloom.launcher.backup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.bloom.launcher.BloomApplication
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Repair a snapshot interrupted by shutdown. Do not start activities in the background. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val application = context.applicationContext as BloomApplication
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                application.settings.reconcileHistory()
            } catch (_: IOException) {
                Log.w("Bloom", "Backup storage unavailable at boot")
            } finally {
                result.finish()
            }
        }
    }
}
