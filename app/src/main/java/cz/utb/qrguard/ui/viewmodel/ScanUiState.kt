package cz.utb.qrguard.ui.viewmodel

import cz.utb.qrguard.model.ScanResult

// Stav ručního rozbalení zkráceného odkazu (bit.ly, tinyurl.com…).
sealed interface ExpansionUiState {
    data object Idle : ExpansionUiState
    data object Loading : ExpansionUiState
    data class Expanded(val targetResult: ScanResult, val chain: List<String>) : ExpansionUiState
    data object NoInternet : ExpansionUiState
    data class Error(val message: String) : ExpansionUiState
}

// Stav ručního ověření odkazu přes Google Safe Browsing API.
sealed interface SafeBrowsingUiState {
    data object Idle : SafeBrowsingUiState
    data object Loading : SafeBrowsingUiState
    data class NoThreatsFound(val checkedUrl: String) : SafeBrowsingUiState
    data class ThreatsFound(val checkedUrl: String, val threatTypes: List<String>) : SafeBrowsingUiState
    data object NotConfigured : SafeBrowsingUiState
    data object NoInternet : SafeBrowsingUiState
    data class Error(val message: String) : SafeBrowsingUiState
}

// Stav, který zobrazuje obrazovka Výsledek.
sealed interface ScanUiState {
    // Zatím nebyl načten žádný QR kód.
    data object Idle : ScanUiState

    // QR kód obsahoval webový odkaz a byl vyhodnocen.
    data class Success(
        val result: ScanResult,
        val expansionState: ExpansionUiState = ExpansionUiState.Idle,
        val safeBrowsingState: SafeBrowsingUiState = SafeBrowsingUiState.Idle,
        // true = kontrola už je v historii (uložená teď nebo otevřená z historie).
        val isSaved: Boolean = false
    ) : ScanUiState

    // QR kód obsahoval něco jiného než webový odkaz (text, e-mail, Wi-Fi…).
    data class NotWebLink(val rawValue: String) : ScanUiState
}
