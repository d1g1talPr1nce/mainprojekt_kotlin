package cz.utb.qrguard.ui.viewmodel

import cz.utb.qrguard.data.AppSettings
import cz.utb.qrguard.data.SettingsRepository
import cz.utb.qrguard.model.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Ukládání kontroly z obrazovky Výsledek do historie.
class ScanViewModelSaveTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeSettingsRepository : SettingsRepository {
        override val settings: StateFlow<AppSettings> = MutableStateFlow(AppSettings())
        override fun setOnlineChecksEnabled(enabled: Boolean) = Unit
        override fun setSafeBrowsingConsentGranted(granted: Boolean) = Unit
    }

    private val history = FakeHistoryRepository()
    private val viewModel = ScanViewModel(
        settingsRepository = FakeSettingsRepository(),
        historyRepository = history
    )

    private val successState get() = viewModel.uiState.value as ScanUiState.Success

    @Test
    fun `nova kontrola neni ulozena dokud uzivatel nestiskne tlacitko`() {
        viewModel.onQrCodeScanned("https://www.utb.cz/")

        assertFalse(successState.isSaved)
        assertEquals(0, history.saveCalls)
    }

    @Test
    fun `ulozeni zapise kontrolu do historie a zavola onSaved`() {
        viewModel.onQrCodeScanned("https://www.utb.cz/")
        var savedCallbackCalled = false

        viewModel.saveCurrentResult { savedCallbackCalled = true }

        assertTrue(successState.isSaved)
        assertTrue(savedCallbackCalled)
        assertEquals(listOf("https://www.utb.cz/"), history.current.map { it.fullUrl })
    }

    @Test
    fun `opakovane ulozeni nevytvori duplicitu`() {
        viewModel.onQrCodeScanned("https://www.utb.cz/")

        viewModel.saveCurrentResult()
        viewModel.saveCurrentResult()

        assertEquals(1, history.saveCalls)
    }

    @Test
    fun `nova kontrola po ulozene jde znovu ulozit`() {
        viewModel.onQrCodeScanned("https://www.utb.cz/")
        viewModel.saveCurrentResult()

        viewModel.onQrCodeScanned("https://fai.utb.cz/")

        assertFalse(successState.isSaved)
    }

    @Test
    fun `kontrola otevrena z historie se znovu neulozi`() {
        val saved = ScanResult(id = 7, fullUrl = "https://www.utb.cz/", domain = "www.utb.cz", warnings = emptyList())

        viewModel.showSavedResult(saved)
        viewModel.saveCurrentResult()

        assertTrue(successState.isSaved)
        assertEquals(0, history.saveCalls)
    }

    @Test
    fun `qr kod bez odkazu nejde ulozit`() {
        viewModel.onQrCodeScanned("WIFI:S:Kolej;T:WPA;P:heslo;;")

        viewModel.saveCurrentResult()

        assertEquals(0, history.saveCalls)
    }

    @Test
    fun `smazani cele historie resetuje priznak ulozeni`() {
        viewModel.onQrCodeScanned("https://www.utb.cz/")
        viewModel.saveCurrentResult()

        viewModel.onHistoryCleared()

        assertFalse(successState.isSaved)
    }

    @Test
    fun `smazani zobrazeného zaznamu z historie umozni znovu ulozit`() {
        val saved = ScanResult(id = 7, fullUrl = "https://www.utb.cz/", domain = "www.utb.cz", warnings = emptyList())
        viewModel.showSavedResult(saved)

        viewModel.onHistoryItemDeleted(saved)

        assertFalse(successState.isSaved)
    }

    @Test
    fun `obnoveni smazaneho zaznamu vrati priznak ulozeni`() {
        val saved = ScanResult(id = 7, fullUrl = "https://www.utb.cz/", domain = "www.utb.cz", warnings = emptyList())
        viewModel.showSavedResult(saved)
        viewModel.onHistoryItemDeleted(saved)

        viewModel.onHistoryItemRestored(saved)

        assertTrue(successState.isSaved)
    }
}
