package com.endroid.fern.overlay

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.endroid.fern.MainActivity
import com.endroid.fern.R
import com.endroid.fern.data.AppLanguages
import com.endroid.fern.data.Prefs

/** Quick Settings tile that toggles the floating stats overlay. */
class OverlayTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguages.wrap(newBase))
    }

    override fun onClick() {
        super.onClick()
        val prefs = Prefs(this)
        if (!Settings.canDrawOverlays(this)) {
            // Permission is granted from inside the app; send the user there.
            openApp()
            return
        }
        // Toggle what is on screen, not the saved setting, which stays on if the system killed Fern.
        val on = !OverlayService.running
        prefs.overlayEnabled = on
        if (on) {
            if (runCatching { OverlayService.start(this) }.isFailure) {
                // The system refused a background start; opening Fern starts the island.
                openApp()
                return
            }
        } else {
            OverlayService.stop(this)
        }
        Toast.makeText(this, if (on) R.string.island_on else R.string.island_off, Toast.LENGTH_SHORT).show()
        render(on)
    }

    private fun render(active: Boolean = OverlayService.running) {
        val tile = qsTile ?: return
        tile.state = if (active && Settings.canDrawOverlays(this)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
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
