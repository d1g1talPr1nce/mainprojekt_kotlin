package cz.utb.qrguard.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.utb.qrguard.data.HistoryRepository
import cz.utb.qrguard.model.ScanResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Stav obrazovky Historie.
data class HistoryUiState(
    val isLoading: Boolean = true,
    val items: List<ScanResult> = emptyList()
)

// ViewModel pro obrazovku Historie. Zná jen rozhraní HistoryRepository,
// o Room nic neví – v testech ho nahradí falešný repozitář.
class HistoryViewModel(
    private val historyRepository: HistoryRepository
) : ViewModel() {

    // Seznam se aktualizuje sám: Room pošle nový seznam po každém uložení i smazání.
    val uiState: StateFlow<HistoryUiState> = historyRepository.observeAll()
        .map { items -> HistoryUiState(isLoading = false, items = items) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState()
        )

    fun delete(result: ScanResult) {
        viewModelScope.launch { historyRepository.delete(result.id) }
    }

    // Vrátí smazanou kontrolu zpět (tlačítko „Zpět“ ve snackbaru).
    // Room jí přidělí nové id, pořadí v seznamu určuje původní čas kontroly.
    fun restore(result: ScanResult) {
        viewModelScope.launch { historyRepository.save(result) }
    }

    companion object {
        fun factory(historyRepository: HistoryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
                        return HistoryViewModel(historyRepository) as T
                    }
                    throw IllegalArgumentException("Neznámý ViewModel: ${modelClass.name}")
                }
            }
    }
}
