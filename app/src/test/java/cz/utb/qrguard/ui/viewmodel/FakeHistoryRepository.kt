package cz.utb.qrguard.ui.viewmodel

import cz.utb.qrguard.data.HistoryRepository
import cz.utb.qrguard.model.ScanResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// Historie v paměti místo Room. Chová se stejně: přidělí id,
// řadí od nejnovější kontroly a po změně pošle nový seznam.
class FakeHistoryRepository : HistoryRepository {

    private val items = MutableStateFlow<List<ScanResult>>(emptyList())
    private var nextId = 1L
    var saveCalls = 0
        private set

    val current: List<ScanResult> get() = items.value

    override fun observeAll(): Flow<List<ScanResult>> =
        items.map { list -> list.sortedByDescending { it.timestamp } }

    override suspend fun save(result: ScanResult) {
        saveCalls++
        items.value = items.value + result.copy(id = nextId++)
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}
