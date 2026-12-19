package com.example.dimmer

import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import java.util.Locale

/** Setup screen: explains how to allow the overlay and add the tile, and sets the dim amount. */
class MainActivity : Activity() {

    private lateinit var allowOverlay: Button
    private lateinit var addTile: Button

    // Shows the language picked with the FI/EN toggle; until one is picked, the system language.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        Prefs.get(newBase).getString(KEY_LANGUAGE, null)?.let {
            applyOverrideConfiguration(Configuration().apply { setLocale(Locale.forLanguageTag(it)) })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val language = findViewById<RadioGroup>(R.id.language)
        val isFinnish = resources.configuration.locales[0].language == "fi"
        language.check(if (isFinnish) R.id.language_fi else R.id.language_en)
        language.setOnCheckedChangeListener { _, checkedId ->
            val picked = if (checkedId == R.id.language_fi) "fi" else "en"
            Prefs.get(this).edit().putString(KEY_LANGUAGE, picked).apply()
            recreate()
        }

        allowOverlay = findViewById(R.id.allow_overlay)
        allowOverlay.setOnClickListener {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }

        // Android 13+ can show a system prompt to add the tile; older versions need the manual steps.
        addTile = findViewById(R.id.add_tile)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            findViewById<TextView>(R.id.setup_step2).setText(R.string.setup_step2_button)
            addTile.visibility = View.VISIBLE
            addTile.setOnClickListener {
                getSystemService(StatusBarManager::class.java).requestAddTileService(
                    ComponentName(this, DimTileService::class.java),
                    getString(R.string.app_name),
                    Icon.createWithResource(this, R.drawable.ic_tile),
                    mainExecutor
                ) { result ->
                    if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                        result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                    ) {
                        Prefs.setTileAdded(this, true)
                        updateButtons()
                    }
                }
            }
        }

        val label = findViewById<TextView>(R.id.dim_value)
        val slider = findViewById<SeekBar>(R.id.dim_slider)
        slider.progress = Prefs.dimPercent(this)
        label.text = getString(R.string.dim_value, slider.progress)
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                label.text = getString(R.string.dim_value, progress)
                Prefs.setDimPercent(this@MainActivity, progress)
                AppOverlay.updateDim(this@MainActivity)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        val versionName = packageManager.getPackageInfo(packageName, 0).versionName
        findViewById<TextView>(R.id.version).text = getString(R.string.version, versionName)
    }

    // Refreshed on every return to this screen, e.g. from the permission setting.
    override fun onResume() {
        super.onResume()
        updateButtons()
    }

    private fun updateButtons() {
        showDone(allowOverlay, Settings.canDrawOverlays(this), R.string.allow_overlay, R.string.overlay_allowed)
        val tileAdded = Prefs.tileAdded(this)
        showDone(addTile, tileAdded, R.string.add_tile, R.string.tile_added)
        // The permission button stays tappable to reach the setting; a done tile request has nothing left to do.
        addTile.isEnabled = !tileAdded
    }

    /** Shows a setup button as done (soft, with a check mark) or still to do. */
    private fun showDone(button: Button, done: Boolean, todoText: Int, doneText: Int) {
        button.setText(if (done) doneText else todoText)
        button.setBackgroundResource(if (done) R.drawable.bg_button_done else R.drawable.bg_button)
        button.setTextColor(getColor(if (done) R.color.accent_text else R.color.on_accent))
    }

    companion object {
        private const val KEY_LANGUAGE = "language"
    }
}
