package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.ScanHistoryRepository
import com.example.data.model.BarcodeItem
import com.example.data.model.BarcodeTypeCategory
import com.example.mlkit.ContextActionHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScannerUiState(
    val isTorchOn: Boolean = false,
    val isFrontCamera: Boolean = false,
    val zoomRatio: Float = 1f,
    val maxZoomRatio: Float = 5f,
    val isScanningPaused: Boolean = false,
    val isBatchMode: Boolean = false,
    val batchCount: Int = 0,
    val activeResult: BarcodeItem? = null,
    val recentScannedToast: String? = null,
    val lastScannedItem: BarcodeItem? = null
)

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ScanHistoryRepository = ScanHistoryRepository(
        AppDatabase.getDatabase(application).scanHistoryDao()
    )

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private val _scanEvents = MutableSharedFlow<BarcodeItem>()
    val scanEvents: SharedFlow<BarcodeItem> = _scanEvents.asSharedFlow()

    fun toggleTorch() {
        _uiState.update { it.copy(isTorchOn = !it.isTorchOn) }
    }

    fun toggleCamera() {
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun setZoomRatio(ratio: Float) {
        _uiState.update { it.copy(zoomRatio = ratio.coerceIn(1f, it.maxZoomRatio)) }
    }

    fun setMaxZoomRatio(max: Float) {
        _uiState.update { it.copy(maxZoomRatio = max.coerceAtLeast(1f)) }
    }

    fun toggleScanningPaused() {
        _uiState.update { it.copy(isScanningPaused = !it.isScanningPaused) }
    }

    fun toggleBatchMode() {
        _uiState.update { it.copy(isBatchMode = !it.isBatchMode) }
    }

    fun dismissActiveResult() {
        _uiState.update { it.copy(activeResult = null, isScanningPaused = false) }
    }

    fun clearToast() {
        _uiState.update { it.copy(recentScannedToast = null, lastScannedItem = null) }
    }

    fun dismissLastScannedItem() {
        _uiState.update { it.copy(lastScannedItem = null) }
    }

    fun onBarcodeDetected(
        item: BarcodeItem,
        vibrate: Boolean,
        beep: Boolean,
        autoCopy: Boolean,
        autoOpenUrl: Boolean
    ) {
        val currentState = _uiState.value
        if (currentState.isScanningPaused || (!currentState.isBatchMode && currentState.activeResult != null)) {
            return
        }

        // Immediately pause in single-scan mode so subsequent frames don't trigger duplicates
        if (!currentState.isBatchMode) {
            _uiState.update { it.copy(isScanningPaused = true) }
        }

        viewModelScope.launch {
            // Persist to Room
            val insertedId = repository.insert(item)
            val savedItem = item.copy(id = insertedId)

            // Audio & Haptics
            ContextActionHelper.triggerHapticAndSound(
                getApplication(),
                vibrate = vibrate,
                beep = beep
            )

            // Auto copy to system clipboard if enabled
            if (autoCopy) {
                val textToCopy = item.rawValue.ifEmpty { item.displayValue }
                ContextActionHelper.copyToClipboard(
                    getApplication(),
                    textToCopy,
                    "Content copied to clipboard"
                )
            }

            // Auto open URL if enabled and item is URL
            if (autoOpenUrl && item.typeCategory == BarcodeTypeCategory.URL && !item.url.isNullOrEmpty()) {
                ContextActionHelper.openUrl(getApplication(), item.url)
            }

            _scanEvents.emit(savedItem)

            if (_uiState.value.isBatchMode) {
                _uiState.update {
                    it.copy(
                        batchCount = it.batchCount + 1,
                        recentScannedToast = "Scanned: ${item.displayValue.take(25)}",
                        lastScannedItem = savedItem
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        activeResult = savedItem,
                        lastScannedItem = savedItem,
                        isScanningPaused = true
                    )
                }
            }
        }
    }

    fun toggleFavorite(item: BarcodeItem) {
        viewModelScope.launch {
            val newFav = !item.isFavorite
            repository.updateFavorite(item.id, newFav)
            _uiState.update { state ->
                if (state.activeResult?.id == item.id) {
                    state.copy(activeResult = state.activeResult.copy(isFavorite = newFav))
                } else state
            }
        }
    }

    fun saveNote(item: BarcodeItem, note: String) {
        viewModelScope.launch {
            repository.updateNote(item.id, note)
            _uiState.update { state ->
                if (state.activeResult?.id == item.id) {
                    state.copy(activeResult = state.activeResult.copy(note = note))
                } else state
            }
        }
    }
}
