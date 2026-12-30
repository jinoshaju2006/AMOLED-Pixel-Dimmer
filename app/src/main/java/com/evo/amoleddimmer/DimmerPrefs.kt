package com.evo.amoleddimmer

import android.content.Context

object DimmerPrefs {
    const val FILE = "evo_oled_settings"
    const val ENABLED = "enabled"
    const val MODE = "mode"
    const val PATTERN = "pattern"\n    const val ORIENTATION = "orientation"
    const val COVERAGE = "coverage"
    const val CELL = "cell"
    const val BLOCK = "block"
    const val HSPACE = "hspace"
    const val VSPACE = "vspace"
    const val SHIFT_INTERVAL = "shift_interval"
    const val SHIFT_DIRECTION = "shift_direction"
    const val SHIFT_DISTANCE = "shift_distance"
    const val COMBINED_ALPHA = "combined_alpha"

    fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun enabled(context: Context) = prefs(context).getBoolean(ENABLED, false)
}
