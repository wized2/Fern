package com.endroid.fern.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.endroid.fern.data.Prefs

/** Brings the island back after a reboot or an app update, if the user left it on. */
class OverlayBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        if (!Prefs(context).overlayEnabled || !Settings.canDrawOverlays(context)) return
        // Some ROMs refuse background starts; the island then stays off until Fern is used.
        runCatching { OverlayService.start(context) }
    }
}
