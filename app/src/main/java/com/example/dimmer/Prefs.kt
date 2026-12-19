package com.example.dimmer

import android.content.Context
import android.content.SharedPreferences

/** Stored settings: the dim amount, whether the tile is added, and the setup screen's language (see MainActivity). */
object Prefs {
    private const val PREFS = "settings"
    private const val KEY_DIM_PERCENT = "dim_percent"
    private const val DEFAULT_DIM_PERCENT = 80
    private const val KEY_TILE_ADDED = "tile_added"

    fun get(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun dimPercent(context: Context) = get(context).getInt(KEY_DIM_PERCENT, DEFAULT_DIM_PERCENT)

    fun setDimPercent(context: Context, percent: Int) =
        get(context).edit().putInt(KEY_DIM_PERCENT, percent).apply()

    // Whether the tile is in Quick Settings, as last reported by DimTileService.
    // Android only reveals this in reply to an add request, which shows a prompt if it's missing.
    fun tileAdded(context: Context) = get(context).getBoolean(KEY_TILE_ADDED, false)

    fun setTileAdded(context: Context, added: Boolean) =
        get(context).edit().putBoolean(KEY_TILE_ADDED, added).apply()
}
