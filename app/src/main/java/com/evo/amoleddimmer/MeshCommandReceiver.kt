package com.evo.amoleddimmer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MeshCommandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = DimmerPrefs.prefs(context)
        when (intent?.action) {
            ACTION_STOP -> prefs.edit().putBoolean(DimmerPrefs.ENABLED, false).apply()\n            ACTION_START -> prefs.edit().putBoolean(DimmerPrefs.ENABLED, true).apply()
            ACTION_UP -> prefs.edit().putInt(DimmerPrefs.COVERAGE, (prefs.getInt(DimmerPrefs.COVERAGE, 50) + 5).coerceAtMost(95)).apply()
            ACTION_DOWN -> prefs.edit().putInt(DimmerPrefs.COVERAGE, (prefs.getInt(DimmerPrefs.COVERAGE, 50) - 5).coerceAtLeast(1)).apply()
            else -> return
        }
        OledAccessibilityService.instance?.refreshMesh()
    }
    companion object {
        const val ACTION_STOP = "com.evo.amoleddimmer.STOP_FILTER"\n        const val ACTION_START = "com.evo.amoleddimmer.START_FILTER"
        const val ACTION_UP = "com.evo.amoleddimmer.COVERAGE_UP"
        const val ACTION_DOWN = "com.evo.amoleddimmer.COVERAGE_DOWN"
    }
}
