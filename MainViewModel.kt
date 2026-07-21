package com.example.volumebar.viewmodel

import android.app.Application
import android.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.volumebar.util.PreferencesManager

/**
 * MainViewModel — holds the UI state for MainActivity and acts as the bridge
 * between the UI layer and the PreferencesManager.
 *
 * Using AndroidViewModel so we can access the Application context (needed to
 * instantiate PreferencesManager) without leaking an Activity reference.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)

    // ── LiveData backing properties ──────────────────────────────────────
    // Each MutableLiveData is private; the public property exposes it as
    // read-only LiveData so only the ViewModel can mutate state.

    private val _alpha = MutableLiveData(prefs.alpha)
    /** Bar opacity 0–255. Maps to the transparency slider (0–100 %). */
    val alpha: LiveData<Int> = _alpha

    private val _heightDp = MutableLiveData(prefs.heightDp)
    /** Bar height in dp. */
    val heightDp: LiveData<Int> = _heightDp

    private val _widthDp = MutableLiveData(prefs.widthDp)
    /** Bar width in dp. */
    val widthDp: LiveData<Int> = _widthDp

    private val _color = MutableLiveData(prefs.color)
    /** ARGB colour of the bar. */
    val color: LiveData<Int> = _color

    private val _startOnBoot = MutableLiveData(prefs.startOnBoot)
    /** Whether the service should auto-start on device boot. */
    val startOnBoot: LiveData<Boolean> = _startOnBoot

    // ── Setters — persist immediately ────────────────────────────────────

    fun setAlpha(value: Int) {
        val clamped = value.coerceIn(0, 255)
        _alpha.value = clamped
        prefs.alpha = clamped
    }

    fun setHeightDp(value: Int) {
        val clamped = value.coerceIn(40, 400)
        _heightDp.value = clamped
        prefs.heightDp = clamped
    }

    fun setWidthDp(value: Int) {
        val clamped = value.coerceIn(4, 40)
        _widthDp.value = clamped
        prefs.widthDp = clamped
    }

    fun setColor(argb: Int) {
        _color.value = argb
        prefs.color = argb
    }

    fun setStartOnBoot(enabled: Boolean) {
        _startOnBoot.value = enabled
        prefs.startOnBoot = enabled
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    /**
     * Returns the alpha value as a 0–100 percentage suitable for a Slider.
     */
    fun alphaAsPercent(): Int = ((_alpha.value ?: PreferencesManager.DEFAULT_ALPHA) / 255f * 100).toInt()

    /**
     * Converts a 0–100 slider percentage back to a 0–255 alpha value.
     */
    fun alphaFromPercent(percent: Int): Int = (percent / 100f * 255).toInt()

    /**
     * Returns the red component extracted from the stored colour as 0–255.
     */
    fun colorRed(): Int   = Color.red(_color.value ?: PreferencesManager.DEFAULT_COLOR)
    fun colorGreen(): Int = Color.green(_color.value ?: PreferencesManager.DEFAULT_COLOR)
    fun colorBlue(): Int  = Color.blue(_color.value ?: PreferencesManager.DEFAULT_COLOR)
}
