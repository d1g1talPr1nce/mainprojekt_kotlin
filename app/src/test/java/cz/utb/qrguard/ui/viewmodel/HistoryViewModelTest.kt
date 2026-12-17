package cz.utb.qrguard.ui.viewmodel

import cz.utb.qrguard.model.ScanResult
import cz.utb.qrguard.model.WarningType
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun result(url: String, timestamp: Long) = ScanResult(
        fullUrl = url,
        domain = url.removePrefix("https://").removePrefix("http://").substringBefore('/'),
        warnings = emptyList(),
        timestamp = timestamp
    )

    // uiState se plní jen při odběru (WhileSubscribed), proto ho v testu odebíráme.
    private fun kotlinx.coroutines.test.TestScope.subscribe(viewModel: HistoryViewModel) {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect {} }
    }

    @Test
    fun `pred nactenim se zobrazi nacitani`() {
        val viewModel = HistoryViewModel(FakeHistoryRepository())

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `prazdna historie neni nacitani ale prazdny seznam`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = HistoryViewModel(FakeHistoryRepository())
        subscribe(viewModel)

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(emptyList<ScanResult>(), viewModel.uiState.value.items)
    }

    @Test
    fun `nejnovejsi kontrola je nahore`() = runTest(mainDispatcherRule.testDispatcher) {
        val repository = FakeHistoryRepository()
        repository.save(result("https://stara.cz/", timestamp = 1_000))
        repository.save(result("https://nova.cz/", timestamp = 2_000))
        val viewModel = HistoryViewModel(repository)
        subscribe(viewModel)

        assertEquals(
            listOf("nova.cz", "stara.cz"),
            viewModel.uiState.value.items.map { it.domain }
        )
    }

    @Test
    fun `smazani odstrani jen vybranou kontrolu`() = runTest(mainDispatcherRule.testDispatcher) {
        val repository = FakeHistoryRepository()
        repository.save(result("https://prvni.cz/", timestamp = 1_000))
        repository.save(result("https://druha.cz/", timestamp = 2_000))
        val viewModel = HistoryViewModel(repository)
        subscribe(viewModel)

        val toDelete = viewModel.uiState.value.items.first { it.domain == "prvni.cz" }
        viewModel.delete(toDelete)

        assertEquals(listOf("druha.cz"), viewModel.uiState.value.items.map { it.domain })
    }

    @Test
    fun `zpet po smazani vrati kontrolu na puvodni misto`() = runTest(mainDispatcherRule.testDispatcher) {
        val repository = FakeHistoryRepository()
        repository.save(result("https://stara.cz/", timestamp = 1_000))
        repository.save(
            result("http://bit.ly/abc", timestamp = 2_000)
                .copy(warnings = listOf(WarningType.INSECURE_HTTP, WarningType.URL_SHORTENER))
        )
        repository.save(result("https://nova.cz/", timestamp = 3_000))
        val viewModel = HistoryViewModel(repository)
        subscribe(viewModel)

        val deleted = viewModel.uiState.value.items.first { it.domain == "bit.ly" }
        viewModel.delete(deleted)
        viewModel.restore(deleted)

        val items = viewModel.uiState.value.items
        assertEquals(listOf("nova.cz", "bit.ly", "stara.cz"), items.map { it.domain })
        assertEquals(deleted.warnings, items[1].warnings)
    }
}
