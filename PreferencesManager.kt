package com.example.volumebar.util

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

/**
 * PreferencesManager — centralises all SharedPreferences reads and writes.
 *
 * Every setting the user can configure in MainActivity is persisted here so
 * the FloatingBarService can restore the exact state after a reboot or
 * process restart.
 */
class PreferencesManager(context: Context) {

    // Use application context to avoid leaking Activity references
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)

    // ── Keys ────────────────────────────────────────────────────────────
    companion object {
        private const val PREF_FILE          = "volumebar_prefs"

        const val KEY_ALPHA      = "bar_alpha"       // 0–255 (semi-transparent default: 178 ≈ 70 %)
        const val KEY_HEIGHT_DP  = "bar_height_dp"   // dp, default 120
        const val KEY_WIDTH_DP   = "bar_width_dp"    // dp, default 8
        const val KEY_COLOR      = "bar_color"       // ARGB int
        const val KEY_START_BOOT = "start_on_boot"   // boolean
        const val KEY_BAR_X      = "bar_x"           // last saved window X position (px)
        const val KEY_BAR_Y      = "bar_y"           // last saved window Y position (px)
        const val KEY_ON_RIGHT   = "bar_on_right"    // true = snapped to right edge

        // Defaults
        const val DEFAULT_ALPHA     = 178
        const val DEFAULT_HEIGHT_DP = 120
        const val DEFAULT_WIDTH_DP  = 8
        val DEFAULT_COLOR           = Color.parseColor("#6200EE") // Material purple
        const val DEFAULT_START_BOOT = false
    }

    // ── Accessors ────────────────────────────────────────────────────────

    /** Opacity of the bar (0–255). */
    var alpha: Int
        get() = prefs.getInt(KEY_ALPHA, DEFAULT_ALPHA)
        set(v) = prefs.edit().putInt(KEY_ALPHA, v).apply()

    /** Height of the bar in density-independent pixels. */
    var heightDp: Int
        get() = prefs.getInt(KEY_HEIGHT_DP, DEFAULT_HEIGHT_DP)
        set(v) = prefs.edit().putInt(KEY_HEIGHT_DP, v).apply()

    /** Width of the bar in density-independent pixels. */
    var widthDp: Int
        get() = prefs.getInt(KEY_WIDTH_DP, DEFAULT_WIDTH_DP)
        set(v) = prefs.edit().putInt(KEY_WIDTH_DP, v).apply()

    /** ARGB colour of the bar. The alpha component is overridden by [alpha]. */
    var color: Int
        get() = prefs.getInt(KEY_COLOR, DEFAULT_COLOR)
        set(v) = prefs.edit().putInt(KEY_COLOR, v).apply()

    /** Whether the service should start automatically after a device reboot. */
    var startOnBoot: Boolean
        get() = prefs.getBoolean(KEY_START_BOOT, DEFAULT_START_BOOT)
        set(v) = prefs.edit().putBoolean(KEY_START_BOOT, v).apply()

    /** Last horizontal window position in pixels (restored on service start). */
    var barX: Int
        get() = prefs.getInt(KEY_BAR_X, 0)
        set(v) = prefs.edit().putInt(KEY_BAR_X, v).apply()

    /** Last vertical window position in pixels (restored on service start). */
    var barY: Int
        get() = prefs.getInt(KEY_BAR_Y, 200)
        set(v) = prefs.edit().putInt(KEY_BAR_Y, v).apply()

    /** Whether the bar is currently snapped to the right edge. */
    var onRight: Boolean
        get() = prefs.getBoolean(KEY_ON_RIGHT, false)
        set(v) = prefs.edit().putBoolean(KEY_ON_RIGHT, v).apply()
}
