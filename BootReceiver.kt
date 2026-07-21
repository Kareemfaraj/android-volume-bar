package com.example.volumebar.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.volumebar.service.FloatingBarService
import com.example.volumebar.util.PreferencesManager

/**
 * BootReceiver — listens for BOOT_COMPLETED and QUICKBOOT_POWERON broadcasts
 * so the floating bar can restart automatically after a device reboot.
 *
 * The user controls this via the "Start on boot" toggle in MainActivity.
 * If the toggle is off, this receiver does nothing.
 *
 * NOTE: On Android 10+ the system may restrict background process starts.
 * Starting a Foreground Service from a BroadcastReceiver is still allowed as
 * long as it is declared in the manifest and the SYSTEM_ALERT_WINDOW permission
 * has already been granted by the user.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Only handle boot actions — guard against unintentional triggers
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON") return

        val prefs = PreferencesManager(context)

        // Respect the user's "start on boot" preference
        if (!prefs.startOnBoot) return

        // Start the foreground service; the system requires startForegroundService
        // on Android 8.0+ when the app is in the background
        val serviceIntent = Intent(context, FloatingBarService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
