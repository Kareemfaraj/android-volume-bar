package com.example.volumebar

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.volumebar.databinding.ActivityMainBinding
import com.example.volumebar.databinding.DialogColorPickerBinding
import com.example.volumebar.service.FloatingBarService
import com.example.volumebar.viewmodel.MainViewModel

/**
 * MainActivity — the settings screen for the Volume Bar app.
 *
 * Layout:
 *  • Start / Stop buttons for the floating bar service
 *  • "Start on boot" toggle switch
 *  • Transparency slider (maps 0-100 % → alpha 0-255)
 *  • Height slider (dp)
 *  • Width slider (dp)
 *  • Color picker button (opens an RGB dialog)
 *
 * All state is owned by MainViewModel and persisted via PreferencesManager.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

    // ── Permission launcher ───────────────────────────────────────────────
    // Used to re-open MainActivity after the user grants overlay permission
    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // The system returned from the Settings screen; re-check permission
        if (Settings.canDrawOverlays(this)) {
            startFloatingBarService()
        } else {
            Toast.makeText(this,
                "Overlay permission is required to show the floating bar",
                Toast.LENGTH_LONG).show()
        }
    }

    // ── Activity lifecycle ────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        observeViewModel()
        setupSliders()
        setupButtons()
        setupColorPicker()
    }

    // ── ViewModel observation ─────────────────────────────────────────────

    /**
     * Observes LiveData from the ViewModel and updates UI controls.
     * This is the single source of truth → no direct SharedPreferences reads here.
     */
    private fun observeViewModel() {
        viewModel.alpha.observe(this) { alpha ->
            // Convert 0-255 alpha to 0-100 % for the slider
            val percent = (alpha / 255f * 100).toInt()
            if (binding.sliderAlpha.progress != percent) {
                binding.sliderAlpha.progress = percent
            }
            binding.labelAlphaValue.text = "$percent%"
        }

        viewModel.heightDp.observe(this) { h ->
            if (binding.sliderHeight.progress != h) binding.sliderHeight.progress = h
            binding.labelHeightValue.text = "${h}dp"
        }

        viewModel.widthDp.observe(this) { w ->
            if (binding.sliderWidth.progress != w) binding.sliderWidth.progress = w
            binding.labelWidthValue.text = "${w}dp"
        }

        viewModel.color.observe(this) { argb ->
            // Show a colour swatch on the button so the user can see their choice
            binding.btnPickColor.setBackgroundColor(argb)
        }

        viewModel.startOnBoot.observe(this) { enabled ->
            if (binding.switchStartOnBoot.isChecked != enabled) {
                binding.switchStartOnBoot.isChecked = enabled
            }
        }
    }

    // ── Sliders ───────────────────────────────────────────────────────────

    private fun setupSliders() {
        // Transparency slider: 0 (fully transparent) → 100 (fully opaque)
        binding.sliderAlpha.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val alpha = (progress / 100f * 255).toInt()
                    viewModel.setAlpha(alpha)
                    notifyServiceStyleChange()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        // Height slider: 40dp → 400dp
        binding.sliderHeight.max = 400
        binding.sliderHeight.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    viewModel.setHeightDp(progress.coerceAtLeast(40))
                    notifyServiceStyleChange()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        // Width slider: 4dp → 40dp
        binding.sliderWidth.max = 40
        binding.sliderWidth.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    viewModel.setWidthDp(progress.coerceAtLeast(4))
                    notifyServiceStyleChange()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    // ── Buttons ───────────────────────────────────────────────────────────

    private fun setupButtons() {
        binding.btnStart.setOnClickListener {
            requestOverlayPermissionAndStart()
        }

        binding.btnStop.setOnClickListener {
            stopFloatingBarService()
        }

        binding.switchStartOnBoot.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setStartOnBoot(isChecked)
        }
    }

    // ── Color picker ──────────────────────────────────────────────────────

    /**
     * Opens a simple RGB dialog with three SeekBars.
     * A proper colour picker library could replace this in a production app.
     */
    private fun setupColorPicker() {
        binding.btnPickColor.setOnClickListener {
            val dialogBinding = DialogColorPickerBinding.inflate(LayoutInflater.from(this))

            // Pre-fill sliders with the current colour's components
            dialogBinding.seekRed.progress   = viewModel.colorRed()
            dialogBinding.seekGreen.progress = viewModel.colorGreen()
            dialogBinding.seekBlue.progress  = viewModel.colorBlue()

            // Live preview swatch inside the dialog
            fun updatePreview() {
                val r = dialogBinding.seekRed.progress
                val g = dialogBinding.seekGreen.progress
                val b = dialogBinding.seekBlue.progress
                dialogBinding.colorPreview.setBackgroundColor(Color.rgb(r, g, b))
            }
            updatePreview()

            val listener = object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) = updatePreview()
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            }
            dialogBinding.seekRed.setOnSeekBarChangeListener(listener)
            dialogBinding.seekGreen.setOnSeekBarChangeListener(listener)
            dialogBinding.seekBlue.setOnSeekBarChangeListener(listener)

            AlertDialog.Builder(this)
                .setTitle("Pick Bar Colour")
                .setView(dialogBinding.root)
                .setPositiveButton("Apply") { _, _ ->
                    val r = dialogBinding.seekRed.progress
                    val g = dialogBinding.seekGreen.progress
                    val b = dialogBinding.seekBlue.progress
                    viewModel.setColor(Color.rgb(r, g, b))
                    notifyServiceStyleChange()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    // ── Service helpers ───────────────────────────────────────────────────

    /**
     * Checks the SYSTEM_ALERT_WINDOW permission.
     * On Android 6.0+ it must be granted from Settings; on earlier versions
     * it is granted at install time (but our minSdk is 26 so always runtime).
     */
    private fun requestOverlayPermissionAndStart() {
        if (Settings.canDrawOverlays(this)) {
            startFloatingBarService()
        } else {
            Toast.makeText(this,
                "Please enable 'Display over other apps' for Volume Bar",
                Toast.LENGTH_LONG).show()

            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        }
    }

    private fun startFloatingBarService() {
        val intent = Intent(this, FloatingBarService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        Toast.makeText(this, "Floating bar started", Toast.LENGTH_SHORT).show()
    }

    private fun stopFloatingBarService() {
        val intent = Intent(this, FloatingBarService::class.java)
        stopService(intent)
        Toast.makeText(this, "Floating bar stopped", Toast.LENGTH_SHORT).show()
    }

    /**
     * Sends ACTION_UPDATE_STYLE to the running service so it re-reads prefs
     * and refreshes the bar's appearance without restarting.
     */
    private fun notifyServiceStyleChange() {
        val intent = Intent(this, FloatingBarService::class.java).apply {
            action = FloatingBarService.ACTION_UPDATE_STYLE
        }
        startService(intent) // No-op if service is not running
    }
}
