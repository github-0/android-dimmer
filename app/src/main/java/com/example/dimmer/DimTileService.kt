package com.example.dimmer

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings tile that switches the dimming (AppOverlay) on and off.
 * Without the "Display over other apps" permission, tapping it opens the setup screen.
 */
class DimTileService : TileService() {

    override fun onTileAdded() = Prefs.setTileAdded(this, true)

    override fun onTileRemoved() = Prefs.setTileAdded(this, false)

    override fun onStartListening() {
        // Also covers a tile added before Dimmer started recording it.
        Prefs.setTileAdded(this, true)
        updateTile()
    }

    override fun onClick() {
        if (AppOverlay.isDimmed || Settings.canDrawOverlays(this)) {
            AppOverlay.toggle(this)
        } else {
            openSetup()
        }
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        tile.state = if (AppOverlay.isDimmed) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    // The Intent version is only called below Android 14, where it isn't deprecated.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openSetup() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
