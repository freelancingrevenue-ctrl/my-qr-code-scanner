package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsState(
    val vibrateOnScan: Boolean = true,
    val beepOnScan: Boolean = true,
    val autoCopy: Boolean = false,
    val autoOpenUrl: Boolean = false,
    val batchScanMode: Boolean = false,
    val useFrontCamera: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences = application.getSharedPreferences("qr_scanner_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        SettingsState(
            vibrateOnScan = prefs.getBoolean("vibrate_on_scan", true),
            beepOnScan = prefs.getBoolean("beep_on_scan", true),
            autoCopy = prefs.getBoolean("auto_copy", false),
            autoOpenUrl = prefs.getBoolean("auto_open_url", false),
            batchScanMode = prefs.getBoolean("batch_scan_mode", false),
            useFrontCamera = prefs.getBoolean("use_front_camera", false)
        )
    )
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    fun setVibrateOnScan(enabled: Boolean) {
        prefs.edit().putBoolean("vibrate_on_scan", enabled).apply()
        _state.update { it.copy(vibrateOnScan = enabled) }
    }

    fun setBeepOnScan(enabled: Boolean) {
        prefs.edit().putBoolean("beep_on_scan", enabled).apply()
        _state.update { it.copy(beepOnScan = enabled) }
    }

    fun setAutoCopy(enabled: Boolean) {
        prefs.edit().putBoolean("auto_copy", enabled).apply()
        _state.update { it.copy(autoCopy = enabled) }
    }

    fun setAutoOpenUrl(enabled: Boolean) {
        prefs.edit().putBoolean("auto_open_url", enabled).apply()
        _state.update { it.copy(autoOpenUrl = enabled) }
    }

    fun setBatchScanMode(enabled: Boolean) {
        prefs.edit().putBoolean("batch_scan_mode", enabled).apply()
        _state.update { it.copy(batchScanMode = enabled) }
    }

    fun setUseFrontCamera(enabled: Boolean) {
        prefs.edit().putBoolean("use_front_camera", enabled).apply()
        _state.update { it.copy(useFrontCamera = enabled) }
    }
}
