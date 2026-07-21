package com.example.volumebar.service

import android.app.*
import android.content.Intent
import android.os.*
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.volumebar.MainActivity
import com.example.volumebar.R
import com.example.volumebar.overlay.FloatingBarView
import com.example.volumebar.util.PreferencesManager

/**
 * FloatingBarService — a Foreground Service that owns the lifetime of the
 * floating overlay bar.
 *
 * A Foreground Service is required because:
 *  1. Android kills background processes aggressively; a foreground service
 *     with a visible notification is protected from this.
 *  2. The overlay window must survive across app switches — it must outlive
 *     the MainActivity process lifecycle.
 *
 * Lifecycle:
 *  • Started via startForegroundService() from MainActivity or BootReceiver.
 *  • Stopped via the "Stop" notification action or the Stop button in MainActivity.
 *  • When stopped, the overlay view is removed from the WindowManager.
 */
class FloatingBarService : Service() {

    companion object {
        const val CHANNEL_ID       = "floating_bar_channel"
        const val NOTIFICATION_ID  = 1001
        const val ACTION_STOP      = "com.example.volumebar.ACTION_STOP"

        /** Intent action to tell the service to refresh the bar's visual style. */
        const val ACTION_UPDATE_STYLE = "com.example.volumebar.ACTION_UPDATE_STYLE"
    }

    private var floatingBarView: FloatingBarView? = null
    private lateinit var windowManager: WindowManager
    private lateinit var prefs: PreferencesManager

    // ── Service lifecycle ─────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs         = PreferencesManager(this)

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        showFloatingBar()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                // User tapped "Stop Floating Bar" in the notification
                stopSelf()
            }
            ACTION_UPDATE_STYLE -> {
                // MainActivity asked us to refresh the bar after settings change
                floatingBarView?.applyStyle()
            }
        }
        // START_STICKY: if the system kills the service, restart it with a
        // null intent so the bar reappears after memory pressure events.
        return START_STICKY
    }

    override fun onDestroy() {
        removeFloatingBar()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null // Not a bound service

    // ── Overlay management ────────────────────────────────────────────────

    /**
     * Creates the FloatingBarView and adds it to the WindowManager.
     * Requires SYSTEM_ALERT_WINDOW permission — checked by MainActivity before
     * starting the service, and double-checked here to be safe.
     */
    private fun showFloatingBar() {
        if (!Settings.canDrawOverlays(this)) return

        val view = FloatingBarView(this, windowManager, prefs)
        floatingBarView = view
        windowManager.addView(view, view.layoutParams)
    }

    /**
     * Safely removes the FloatingBarView from the WindowManager.
     */
    private fun removeFloatingBar() {
        floatingBarView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
                // View was already removed or was never added — safe to ignore
            }
        }
        floatingBarView = null
    }

    // ── Notification ──────────────────────────────────────────────────────

    /**
     * Creates the notification channel required on Android 8.0+.
     * Safe to call multiple times — the system ignores duplicate registrations.
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Floating Volume Bar",
                NotificationManager.IMPORTANCE_LOW // Low = no sound, no popup
            ).apply {
                description = "Persistent notification while the floating bar is active"
            }
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    /**
     * Builds the persistent foreground notification with a "Stop" action button.
     */
    private fun buildNotification(): Notification {
        // Tapping the notification body opens MainActivity
        val openIntent = Intent(this, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // "Stop Floating Bar" action broadcasts ACTION_STOP back to the service
        val stopIntent = Intent(this, FloatingBarService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Volume Bar active")
            .setContentText("Drag the bar to adjust media volume")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openPi)
            .setOngoing(true)   // Cannot be swiped away
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                R.drawable.ic_notification,
                "Stop Floating Bar",
                stopPi
            )
            .build()
    }
}
