package com.evo.amoleddimmer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MeshCommandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_STOP) {
            DimmerPrefs.prefs(context).edit().putBoolean(DimmerPrefs.ENABLED, false).apply()
            OledAccessibilityService.instance?.refreshMesh()
        }
    }
    companion object { const val ACTION_STOP = "com.evo.amoleddimmer.STOP_FILTER" }
}
