package com.endroid.fern.overlay

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.endroid.fern.MainActivity
import com.endroid.fern.data.Prefs

/** Quick Settings tile that toggles the floating stats overlay. */
class OverlayTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        val prefs = Prefs(this)
        if (!Settings.canDrawOverlays(this)) {
            // Permission is granted from inside the app; send the user there.
            openApp()
            return
        }
        val on = !prefs.overlayEnabled
        prefs.overlayEnabled = on
        if (on) OverlayService.start(this) else OverlayService.stop(this)
        render()
    }

    private fun render() {
        val tile = qsTile ?: return
        val active = Prefs(this).overlayEnabled && Settings.canDrawOverlays(this)
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            val pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
