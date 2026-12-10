package cz.utb.qrguard.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.utb.qrguard.data.AppSettings
import cz.utb.qrguard.data.HistoryRepository
import cz.utb.qrguard.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ViewModel pro obrazovku Nastavení – spravuje předvolby online kontrol a smazání historie.
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings

    private val _isClearingHistory = MutableStateFlow(false)
    val isClearingHistory: StateFlow<Boolean> = _isClearingHistory.asStateFlow()

    fun setOnlineChecksEnabled(enabled: Boolean) {
        settingsRepository.setOnlineChecksEnabled(enabled)
    }

    fun setSafeBrowsingConsentGranted(granted: Boolean) {
        settingsRepository.setSafeBrowsingConsentGranted(granted)
    }

    fun clearAllHistory(onCleared: () -> Unit) {
        if (_isClearingHistory.value) return
        viewModelScope.launch {
            _isClearingHistory.value = true
            try {
                historyRepository.deleteAll()
                onCleared()
            } finally {
                _isClearingHistory.value = false
            }
        }
    }

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            historyRepository: HistoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                    return SettingsViewModel(settingsRepository, historyRepository) as T
                }
                throw IllegalArgumentException("Neznámý ViewModel: ${modelClass.name}")
            }
        }
    }
}
