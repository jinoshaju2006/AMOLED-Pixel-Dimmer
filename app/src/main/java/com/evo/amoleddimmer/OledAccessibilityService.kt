package com.evo.amoleddimmer

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.app.NotificationCompat

class OledAccessibilityService : AccessibilityService() {
    private var windowManager: WindowManager? = null
    private var meshView: MeshView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())
    private var shiftRunnable: Runnable? = null
    private var shiftStep = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        if (DimmerPrefs.enabled(this)) showMesh()
        postNotification()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally do not inspect event contents or app/window information.
        // The service exists only to own the system-managed accessibility overlay lifecycle.
    }

    override fun onInterrupt() = Unit

    fun refreshMesh() {
        if (DimmerPrefs.enabled(this)) {
            if (meshView == null) showMesh() else {
                meshView?.configure(DimmerPrefs.prefs(this))
                configureShifting()
            }
        } else removeMesh()
        postNotification()
    }

    private fun showMesh() {
        if (meshView != null) return
        val wm = windowManager ?: return
        val view = MeshView(this)
        view.configure(DimmerPrefs.prefs(this))
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        try {
            wm.addView(view, params)
            meshView = view
            layoutParams = params
            configureShifting()
        } catch (_: Exception) {
            meshView = null
        }
    }

    private fun configureShifting() {
        shiftRunnable?.let(handler::removeCallbacks)
        shiftRunnable = null
        val prefs = DimmerPrefs.prefs(this)
        val intervalSeconds = prefs.getInt(DimmerPrefs.SHIFT_INTERVAL, 0)
        if (intervalSeconds <= 0 || meshView == null) return
        val distance = prefs.getInt(DimmerPrefs.SHIFT_DISTANCE, 2).coerceIn(1, 20) *
            resources.displayMetrics.density
        val direction = prefs.getInt(DimmerPrefs.SHIFT_DIRECTION, 0)
        val runnable = object : Runnable {
            override fun run() {
                val (dx, dy) = when (direction) {
                    1 -> 0f to distance
                    2 -> distance to distance
                    else -> distance to 0f
                }
                meshView?.shift(dx, dy)
                handler.postDelayed(this, intervalSeconds * 1000L)
            }
        }
        shiftRunnable = runnable
        handler.postDelayed(runnable, intervalSeconds * 1000L)
    }

    private fun removeMesh() {
        shiftRunnable?.let(handler::removeCallbacks)
        shiftRunnable = null
        val view = meshView
        if (view != null) {
            try { windowManager?.removeView(view) } catch (_: Exception) { }
        }
        meshView = null
        layoutParams = null
    }

    private fun postNotification() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "evo_oled_filter"
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channelId, "EVO OLED Dimmer", NotificationManager.IMPORTANCE_LOW))
        }
        fun actionPending(action: String, requestCode: Int): android.app.PendingIntent {
            val intent = Intent(this, MeshCommandReceiver::class.java).setAction(action)
            return android.app.PendingIntent.getBroadcast(
                this, requestCode, intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= 23) android.app.PendingIntent.FLAG_IMMUTABLE else 0)
            )
        }
        val active = meshView != null
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("EVO OLED DIMMER")
            .setContentText(if (active) "Black mesh filter is active • ${DimmerPrefs.prefs(this).getInt(DimmerPrefs.COVERAGE,50)}%" else "Accessibility service is ready")
            .setOngoing(active)
            .addAction(android.R.drawable.ic_media_previous, "−5%", actionPending(MeshCommandReceiver.ACTION_DOWN, 12))
            .addAction(android.R.drawable.ic_media_next, "+5%", actionPending(MeshCommandReceiver.ACTION_UP, 13))
            .addAction(android.R.drawable.ic_media_pause, "Stop", actionPending(MeshCommandReceiver.ACTION_STOP, 11))\n            .apply { if (!active) addAction(android.R.drawable.ic_media_play, "Enable", actionPending(MeshCommandReceiver.ACTION_START, 14)) }
            .build()
        manager.notify(41, notification)
    }

    override fun onDestroy() {
        removeMesh()
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(41)
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile var instance: OledAccessibilityService? = null
            private set
    }
}
