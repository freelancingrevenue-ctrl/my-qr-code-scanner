package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.ScanHistoryRepository
import com.example.data.model.BarcodeItem
import com.example.data.model.BarcodeTypeCategory
import com.example.mlkit.ContextActionHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HistoryUiState(
    val searchQuery: String = "",
    val selectedCategoryFilter: String? = null, // null for All, or category name
    val onlyFavorites: Boolean = false,
    val selectedItem: BarcodeItem? = null
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ScanHistoryRepository = ScanHistoryRepository(
        AppDatabase.getDatabase(application).scanHistoryDao()
    )

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val historyList: StateFlow<List<BarcodeItem>> = combine(
        _uiState,
        repository.allHistory
    ) { state, allList ->
        var filtered = allList

        if (state.onlyFavorites) {
            filtered = filtered.filter { it.isFavorite }
        }

        if (!state.selectedCategoryFilter.isNullOrBlank()) {
            filtered = filtered.filter { it.typeCategory.name.equals(state.selectedCategoryFilter, ignoreCase = true) }
        }

        if (state.searchQuery.isNotBlank()) {
            val q = state.searchQuery.trim().lowercase()
            filtered = filtered.filter {
                it.rawValue.lowercase().contains(q) ||
                it.displayValue.lowercase().contains(q) ||
                it.note.lowercase().contains(q) ||
                it.formatName.lowercase().contains(q)
            }
        }

        filtered
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setCategoryFilter(category: String?) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun toggleOnlyFavorites() {
        _uiState.update { it.copy(onlyFavorites = !it.onlyFavorites) }
    }

    fun selectItem(item: BarcodeItem?) {
        _uiState.update { it.copy(selectedItem = item) }
    }

    fun toggleFavorite(item: BarcodeItem) {
        viewModelScope.launch {
            val newFav = !item.isFavorite
            repository.updateFavorite(item.id, newFav)
            _uiState.update { state ->
                if (state.selectedItem?.id == item.id) {
                    state.copy(selectedItem = state.selectedItem.copy(isFavorite = newFav))
                } else state
            }
        }
    }

    fun saveNote(item: BarcodeItem, note: String) {
        viewModelScope.launch {
            repository.updateNote(item.id, note)
            _uiState.update { state ->
                if (state.selectedItem?.id == item.id) {
                    state.copy(selectedItem = state.selectedItem.copy(note = note))
                } else state
            }
        }
    }

    fun deleteItem(item: BarcodeItem) {
        viewModelScope.launch {
            repository.deleteById(item.id)
            if (_uiState.value.selectedItem?.id == item.id) {
                _uiState.update { it.copy(selectedItem = null) }
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
            _uiState.update { it.copy(selectedItem = null) }
        }
    }

    fun exportHistoryAsCsv() {
        viewModelScope.launch {
            val items = historyList.value
            if (items.isEmpty()) return@launch

            val sb = StringBuilder()
            sb.append("ID,Type,Format,Content,Timestamp,Note,Favorite\n")
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            items.forEach { item ->
                val dateStr = sdf.format(Date(item.timestamp))
                val escapedContent = item.rawValue.replace("\"", "\"\"")
                val escapedNote = item.note.replace("\"", "\"\"")
                sb.append("${item.id},${item.typeCategory.name},${item.formatName},\"$escapedContent\",$dateStr,\"$escapedNote\",${item.isFavorite}\n")
            }
            ContextActionHelper.shareText(getApplication(), sb.toString(), "Export QR Scanner History (CSV)")
        }
    }
}
