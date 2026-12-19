package com.example.dimmer

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.input.InputManager
import android.os.Build
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams

/**
 * Dim layer drawn with the "Display over other apps" permission, switched by the tile.
 * Android draws it below the status and navigation bars, so those stay bright, and doesn't
 * show it over the lock screen. Apps can also hide it while they're open (Android 12+).
 *
 * The app's process stays alive while the layer is shown: Android treats a process with a
 * visible overlay window as perceptible and doesn't kill it for memory.
 */
object AppOverlay {

    private var overlay: View? = null

    val isDimmed get() = overlay != null

    fun toggle(context: Context) {
        val app = context.applicationContext
        val windowManager = app.getSystemService(WindowManager::class.java)
        val current = overlay
        if (current != null) {
            windowManager.removeView(current)
            overlay = null
        } else {
            val view = View(app).apply { setBackgroundColor(Color.BLACK) }
            windowManager.addView(view, params(app))
            overlay = view
        }
    }

    /** Applies a changed dim amount to the layer while it's shown. */
    fun updateDim(context: Context) {
        val view = overlay ?: return
        val app = context.applicationContext
        app.getSystemService(WindowManager::class.java).updateViewLayout(view, params(app))
    }

    private fun params(context: Context) = LayoutParams(
        LayoutParams.MATCH_PARENT,
        LayoutParams.MATCH_PARENT,
        LayoutParams.TYPE_APPLICATION_OVERLAY,
        LayoutParams.FLAG_NOT_TOUCHABLE or LayoutParams.FLAG_NOT_FOCUSABLE or
            LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply {
        fitInsetsTypes = 0
        layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        alpha = Prefs.dimPercent(context) / 100f
        // Android 12+ blocks touches through an app's overlay above this window opacity (0.8 by default).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alpha = minOf(alpha, context.getSystemService(InputManager::class.java).maximumObscuringOpacityForTouch)
        }
    }
}
