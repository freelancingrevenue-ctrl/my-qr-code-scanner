package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.ScanHistoryRepository
import com.example.data.model.BarcodeItem
import com.example.mlkit.MlKitImageScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImageScanUiState(
    val selectedImageUri: Uri? = null,
    val selectedBitmap: Bitmap? = null,
    val isScanning: Boolean = false,
    val detectedBarcodes: List<BarcodeItem> = emptyList(),
    val activeResult: BarcodeItem? = null,
    val errorMessage: String? = null
)

class ImageScanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ScanHistoryRepository = ScanHistoryRepository(
        AppDatabase.getDatabase(application).scanHistoryDao()
    )

    private val _uiState = MutableStateFlow(ImageScanUiState())
    val uiState: StateFlow<ImageScanUiState> = _uiState.asStateFlow()

    fun onImageSelected(uri: Uri?) {
        if (uri == null) return
        _uiState.update { it.copy(selectedImageUri = uri, isScanning = true, errorMessage = null, detectedBarcodes = emptyList()) }

        viewModelScope.launch {
            val bitmap = MlKitImageScanner.loadBitmapFromUri(getApplication(), uri)
            if (bitmap != null) {
                val results = MlKitImageScanner.scanBitmap(bitmap)
                // Persist detected barcodes
                val savedResults = results.map { item ->
                    val id = repository.insert(item)
                    item.copy(id = id)
                }

                _uiState.update {
                    it.copy(
                        selectedBitmap = bitmap,
                        isScanning = false,
                        detectedBarcodes = savedResults,
                        activeResult = savedResults.firstOrNull(),
                        errorMessage = if (savedResults.isEmpty()) "No QR code or barcode found in this image" else null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        errorMessage = "Failed to load selected image"
                    )
                }
            }
        }
    }

    fun selectBarcode(item: BarcodeItem) {
        _uiState.update { it.copy(activeResult = item) }
    }

    fun dismissActiveResult() {
        _uiState.update { it.copy(activeResult = null) }
    }

    fun clear() {
        _uiState.update { ImageScanUiState() }
    }

    fun toggleFavorite(item: BarcodeItem) {
        viewModelScope.launch {
            val newFav = !item.isFavorite
            repository.updateFavorite(item.id, newFav)
            _uiState.update { state ->
                val updatedList = state.detectedBarcodes.map { if (it.id == item.id) it.copy(isFavorite = newFav) else it }
                val updatedActive = if (state.activeResult?.id == item.id) state.activeResult.copy(isFavorite = newFav) else state.activeResult
                state.copy(detectedBarcodes = updatedList, activeResult = updatedActive)
            }
        }
    }

    fun saveNote(item: BarcodeItem, note: String) {
        viewModelScope.launch {
            repository.updateNote(item.id, note)
            _uiState.update { state ->
                val updatedList = state.detectedBarcodes.map { if (it.id == item.id) it.copy(note = note) else it }
                val updatedActive = if (state.activeResult?.id == item.id) state.activeResult.copy(note = note) else state.activeResult
                state.copy(detectedBarcodes = updatedList, activeResult = updatedActive)
            }
        }
    }
}
