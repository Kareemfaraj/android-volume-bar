package com.example.volumebar.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.*
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.example.volumebar.util.PreferencesManager
import kotlin.math.abs

/**
 * FloatingBarView — the actual overlay view that sits above all other apps.
 *
 * Responsibilities:
 *  • Draw a rounded, semi-transparent vertical bar.
 *  • Handle drag to reposition (with edge snapping on release).
 *  • Convert vertical drag distance into AudioManager MEDIA volume changes.
 *  • Vibrate on reaching min/max volume limits.
 *  • Persist its last position via PreferencesManager.
 */
class FloatingBarView(
    private val context: Context,
    private val windowManager: WindowManager,
    private val prefs: PreferencesManager
) : View(context) {

    // ── AudioManager ─────────────────────────────────────────────────────
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val maxVolume    = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    // ── Vibrator (API-level-safe) ─────────────────────────────────────────
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

    // ── WindowManager layout params (mutable — updated on drag/snap) ──────
    val layoutParams: WindowManager.LayoutParams = WindowManager.LayoutParams(
        dpToPx(prefs.widthDp),
        dpToPx(prefs.heightDp),
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        // FLAG_NOT_FOCUSABLE  → keyboard / back button still work in underlying apps
        // FLAG_NOT_TOUCH_MODAL → touches outside the view go to the app below
        // FLAG_LAYOUT_NO_LIMITS → allow positioning partially off-screen
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        android.graphics.PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = prefs.barX
        y = prefs.barY
    }

    // ── Touch tracking ────────────────────────────────────────────────────
    private var touchStartRawY    = 0f   // raw Y when finger touched down
    private var touchStartWindowY = 0    // window Y when finger touched down
    private var volumeAtTouchStart = 0   // media volume when finger touched down
    private var totalDragPx       = 0f   // accumulated vertical drag since touch-down
    private var hasVibrated       = false // prevent rapid repeated vibration in one drag

    /**
     * Number of pixels of vertical drag equivalent to one volume step.
     * Smaller value = more sensitive. Default: 40 px per step.
     */
    private val pxPerVolumeStep = 40

    init {
        applyStyle()
        setOnTouchListener { _, event -> onBarTouch(event); true }
    }

    // ── Public API ────────────────────────────────────────────────────────

    /**
     * Re-applies colour, alpha, width, and height from prefs.
     * Call this after the user changes settings in MainActivity.
     */
    fun applyStyle() {
        val barColor = prefs.color
        val alpha    = prefs.alpha

        // Build a rounded-rectangle drawable for the bar background
        val drawable = GradientDrawable().apply {
            shape         = GradientDrawable.RECTANGLE
            cornerRadius  = dpToPx(6).toFloat() // rounded corners
            setColor(Color.argb(
                alpha,
                Color.red(barColor),
                Color.green(barColor),
                Color.blue(barColor)
            ))
        }
        background = drawable

        // Update dimensions in the layout params and tell the WM to resize
        val newW = dpToPx(prefs.widthDp)
        val newH = dpToPx(prefs.heightDp)
        if (layoutParams.width != newW || layoutParams.height != newH) {
            layoutParams.width  = newW
            layoutParams.height = newH
            try { windowManager.updateViewLayout(this, layoutParams) }
            catch (_: Exception) { /* view not yet attached – will apply at add time */ }
        }
    }

    // ── Touch handler ─────────────────────────────────────────────────────

    private fun onBarTouch(event: MotionEvent) {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchStartRawY    = event.rawY
                touchStartWindowY = layoutParams.y
                volumeAtTouchStart = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                totalDragPx       = 0f
                hasVibrated       = false
            }

            MotionEvent.ACTION_MOVE -> {
                val dy = event.rawY - touchStartRawY
                totalDragPx = dy

                // ── Reposition the bar vertically ──────────────────────────
                layoutParams.y = touchStartWindowY + dy.toInt()
                windowManager.updateViewLayout(this, layoutParams)
                prefs.barY = layoutParams.y

                // ── Adjust volume ──────────────────────────────────────────
                // Negative dy = dragged UP  → increase volume
                // Positive dy = dragged DOWN → decrease volume
                val steps      = (-dy / pxPerVolumeStep).toInt()
                val newVolume  = (volumeAtTouchStart + steps).coerceIn(0, maxVolume)
                val curVolume  = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

                if (newVolume != curVolume) {
                    audioManager.setStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        newVolume,
                        0 // flags: 0 = silent flag (no system UI)
                    )
                }

                // Vibrate when hitting the boundary (once per drag gesture)
                if (!hasVibrated && (newVolume == 0 || newVolume == maxVolume)) {
                    vibrateShort()
                    hasVibrated = true
                }
                // Reset the latch if the user reverses direction away from the edge
                if (newVolume in 1 until maxVolume) hasVibrated = false
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // Snap the bar to the nearest screen edge (left or right)
                snapToEdge()
            }
        }
    }

    // ── Edge snapping ─────────────────────────────────────────────────────

    private fun snapToEdge() {
        val displayMetrics = context.resources.displayMetrics
        val screenWidth    = displayMetrics.widthPixels
        val barWidth       = layoutParams.width
        val currentX       = layoutParams.x

        // Decide which edge is closer
        val snapRight = currentX > screenWidth / 2 - barWidth / 2

        layoutParams.x = if (snapRight) screenWidth - barWidth else 0
        windowManager.updateViewLayout(this, layoutParams)

        prefs.barX    = layoutParams.x
        prefs.onRight = snapRight
    }

    // ── Vibration ─────────────────────────────────────────────────────────

    private fun vibrateShort() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(40)
        }
    }

    // ── Utility ───────────────────────────────────────────────────────────

    /** Converts dp to pixels using the current display density. */
    fun dpToPx(dp: Int): Int =
        (dp * context.resources.displayMetrics.density + 0.5f).toInt()
}
