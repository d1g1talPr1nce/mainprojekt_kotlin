package cz.utb.qrguard.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.utb.qrguard.data.HistoryRepository
import cz.utb.qrguard.data.SettingsRepository
import cz.utb.qrguard.model.ScanResult
import cz.utb.qrguard.model.UrlAnalyzer
import cz.utb.qrguard.network.ExpansionResult
import cz.utb.qrguard.network.RedirectingShortLinkExpander
import cz.utb.qrguard.network.SafeBrowsingChecker
import cz.utb.qrguard.network.SafetyVerdict
import cz.utb.qrguard.network.ShortLinkExpander
import cz.utb.qrguard.network.UnconfiguredSafeBrowsingChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Sdílený ViewModel pro Skener a Výsledek. Obrazovky z něj jen čtou stav
// a hlásí události – samy nevyhodnocují odkaz ani nepracují s daty.
class ScanViewModel(
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
    private val shortLinkExpander: ShortLinkExpander = RedirectingShortLinkExpander(),
    private val safeBrowsingChecker: SafeBrowsingChecker = UnconfiguredSafeBrowsingChecker()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    // Zavolá Skener po načtení QR kódu. Nikdy nespouští síťové kontroly automaticky.
    fun onQrCodeScanned(rawValue: String) {
        val result = UrlAnalyzer.analyze(rawValue)
        _uiState.value = if (result != null) {
            ScanUiState.Success(result)
        } else {
            ScanUiState.NotWebLink(rawValue)
        }
    }

    // Zobrazí kontrolu uloženou v historii. Je už uložená, proto isSaved = true.
    // Online kontroly se nepřenáší – uživatel je může spustit znovu tlačítkem.
    fun showSavedResult(result: ScanResult) {
        _uiState.value = ScanUiState.Success(result = result, isSaved = true)
    }

    // Uloží aktuální kontrolu do historie po stisku tlačítka „Uložit do historie“.
    // Druhé stisknutí nic neudělá, aby v historii nevznikly duplicity.
    fun saveCurrentResult(onSaved: () -> Unit = {}) {
        val current = _uiState.value as? ScanUiState.Success ?: return
        if (current.isSaved) return

        // Stav nastavíme hned, aby rychlé dvojité klepnutí neuložilo kontrolu dvakrát.
        _uiState.value = current.copy(isSaved = true)

        viewModelScope.launch {
            historyRepository.save(current.result)
            onSaved()
        }
    }

    // Označí aktuální kontrolu jako neuloženou, pokud byla smazána z historie.
    fun onHistoryItemDeleted(deleted: ScanResult) {
        val current = _uiState.value as? ScanUiState.Success ?: return
        if (!current.isSaved) return
        val matchesById = deleted.id != 0L && current.result.id == deleted.id
        val matchesByContent =
            current.result.fullUrl == deleted.fullUrl && current.result.timestamp == deleted.timestamp
        if (matchesById || matchesByContent) {
            _uiState.value = current.copy(isSaved = false)
        }
    }

    // Vrátí příznak uložení zpět, pokud uživatel v Historii klikl na „Zpět“ (Undo).
    fun onHistoryItemRestored(restored: ScanResult) {
        val current = _uiState.value as? ScanUiState.Success ?: return
        val matchesByContent =
            current.result.fullUrl == restored.fullUrl && current.result.timestamp == restored.timestamp
        if (matchesByContent) {
            _uiState.value = current.copy(isSaved = true)
        }
    }

    // Po smazání celé historie v Nastavení není žádný zobrazený výsledek uložený.
    fun onHistoryCleared() {
        val current = _uiState.value as? ScanUiState.Success ?: return
        if (current.isSaved) {
            _uiState.value = current.copy(isSaved = false)
        }
    }

    // Ruční rozbalení zkráceného odkazu po stisku tlačítka.
    fun expandShortLink() {
        if (!settingsRepository.settings.value.onlineChecksEnabled) return
        val current = _uiState.value as? ScanUiState.Success ?: return
        if (current.expansionState is ExpansionUiState.Loading) return

        val scannedUrl = current.result.fullUrl
        _uiState.value = current.copy(expansionState = ExpansionUiState.Loading)

        viewModelScope.launch {
            val expansion = shortLinkExpander.expand(scannedUrl)
            val latest = _uiState.value as? ScanUiState.Success ?: return@launch
            if (latest.result.fullUrl != scannedUrl) return@launch

            _uiState.value = when (expansion) {
                is ExpansionResult.Expanded -> {
                    val targetResult = UrlAnalyzer.analyze(expansion.finalUrl)
                    if (targetResult != null) {
                        // Po rozbalení vynulujeme Safe Browsing stav, aby šlo nově ověřit cílovou adresu.
                        latest.copy(
                            expansionState = ExpansionUiState.Expanded(targetResult, expansion.chain),
                            safeBrowsingState = SafeBrowsingUiState.Idle
                        )
                    } else {
                        latest.copy(
                            expansionState = ExpansionUiState.Error(
                                "Rozbalený cíl není platný webový odkaz."
                            )
                        )
                    }
                }

                ExpansionResult.NotShortLink ->
                    latest.copy(
                        expansionState = ExpansionUiState.Error(
                            "Tento odkaz nevede přes známý zkracovač."
                        )
                    )

                is ExpansionResult.NoRedirect ->
                    latest.copy(
                        expansionState = ExpansionUiState.Error(
                            "Zkracovač nepřesměroval (HTTP ${expansion.statusCode}). Odkaz pravděpodobně neexistuje."
                        )
                    )

                is ExpansionResult.TooManyRedirects ->
                    latest.copy(
                        expansionState = ExpansionUiState.Error(
                            "Odkaz má příliš mnoho přesměrování (pravděpodobně smyčka)."
                        )
                    )

                is ExpansionResult.InvalidTarget ->
                    latest.copy(
                        expansionState = ExpansionUiState.Error(
                            "Přesměrování vede na neplatný nebo newebový cíl."
                        )
                    )

                ExpansionResult.NoInternet ->
                    latest.copy(expansionState = ExpansionUiState.NoInternet)

                is ExpansionResult.NetworkError ->
                    latest.copy(
                        expansionState = ExpansionUiState.Error(
                            "Nepodařilo se rozbalit odkaz. Zkontrolujte připojení a zkuste to znovu."
                        )
                    )
            }
        }
    }

    // Ruční ověření přes Google Safe Browsing (vyžaduje povolené online kontroly a souhlas).
    fun checkSafeBrowsing() {
        val currentSettings = settingsRepository.settings.value
        if (!currentSettings.onlineChecksEnabled || !currentSettings.safeBrowsingConsentGranted) return

        val current = _uiState.value as? ScanUiState.Success ?: return
        if (current.safeBrowsingState is SafeBrowsingUiState.Loading) return

        val scannedUrl = current.result.fullUrl
        // Pokud už byl zkracovač rozbalený, ověříme rovnou skutečnou cílovou adresu.
        val urlToCheck = (current.expansionState as? ExpansionUiState.Expanded)
            ?.targetResult?.fullUrl ?: scannedUrl

        _uiState.value = current.copy(safeBrowsingState = SafeBrowsingUiState.Loading)

        viewModelScope.launch {
            val verdict = safeBrowsingChecker.check(urlToCheck)
            val latest = _uiState.value as? ScanUiState.Success ?: return@launch
            if (latest.result.fullUrl != scannedUrl) return@launch

            val nextSafeBrowsingState = when (verdict) {
                SafetyVerdict.NoThreatsFound ->
                    SafeBrowsingUiState.NoThreatsFound(urlToCheck)

                is SafetyVerdict.ThreatsFound ->
                    SafeBrowsingUiState.ThreatsFound(urlToCheck, verdict.threatTypes)

                SafetyVerdict.NotConfigured ->
                    SafeBrowsingUiState.NotConfigured

                SafetyVerdict.NoInternet ->
                    SafeBrowsingUiState.NoInternet

                is SafetyVerdict.Error ->
                    SafeBrowsingUiState.Error(verdict.message)
            }

            _uiState.value = latest.copy(safeBrowsingState = nextSafeBrowsingState)
        }
    }

    fun grantConsentAndCheckSafeBrowsing() {
        settingsRepository.setSafeBrowsingConsentGranted(true)
        checkSafeBrowsing()
    }

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            historyRepository: HistoryRepository,
            shortLinkExpander: ShortLinkExpander = RedirectingShortLinkExpander(),
            safeBrowsingChecker: SafeBrowsingChecker = UnconfiguredSafeBrowsingChecker()
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ScanViewModel::class.java)) {
                    return ScanViewModel(
                        settingsRepository = settingsRepository,
                        historyRepository = historyRepository,
                        shortLinkExpander = shortLinkExpander,
                        safeBrowsingChecker = safeBrowsingChecker
                    ) as T
                }
                throw IllegalArgumentException("Neznámý ViewModel: ${modelClass.name}")
            }
        }
    }
}
