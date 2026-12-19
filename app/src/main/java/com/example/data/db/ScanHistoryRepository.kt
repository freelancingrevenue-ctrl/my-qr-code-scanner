package com.example.data.db

import com.example.data.model.BarcodeItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ScanHistoryRepository(private val dao: ScanHistoryDao) {

    val allHistory: Flow<List<BarcodeItem>> = dao.getAllHistory().map { list ->
        list.map { it.toBarcodeItem() }
    }

    val favorites: Flow<List<BarcodeItem>> = dao.getFavorites().map { list ->
        list.map { it.toBarcodeItem() }
    }

    fun getHistoryByCategory(category: String): Flow<List<BarcodeItem>> =
        dao.getHistoryByCategory(category).map { list ->
            list.map { it.toBarcodeItem() }
        }

    fun searchHistory(query: String): Flow<List<BarcodeItem>> =
        dao.searchHistory(query).map { list ->
            list.map { it.toBarcodeItem() }
        }

    suspend fun insert(item: BarcodeItem): Long {
        val entity = ScanHistoryEntity.fromBarcodeItem(item)
        return dao.insert(entity)
    }

    suspend fun updateFavorite(id: Long, isFavorite: Boolean) {
        dao.updateFavorite(id, isFavorite)
    }

    suspend fun updateNote(id: Long, note: String) {
        dao.updateNote(id, note)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
