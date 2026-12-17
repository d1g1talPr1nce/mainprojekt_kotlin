package cz.utb.qrguard.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cz.utb.qrguard.model.ScanResult
import cz.utb.qrguard.model.WarningType
import cz.utb.qrguard.ui.theme.QRGuardTheme
import cz.utb.qrguard.ui.viewmodel.HistoryUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Obrazovka Historie – seznam uložených kontrol, nejnovější nahoře.
// Sama nic nenačítá ani nemaže, jen zobrazí stav a ohlásí události.
@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onOpenResult: (ScanResult) -> Unit,
    onDelete: (ScanResult) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Historie kontrol",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        when {
            uiState.isLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            uiState.items.isEmpty() -> EmptyHistory()

            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.items, key = { it.id }) { result ->
                    HistoryItem(
                        result = result,
                        onClick = { onOpenResult(result) },
                        onDelete = { onDelete(result) }
                    )
                }
                item { Spacer(Modifier.padding(bottom = 8.dp)) }
            }
        }
    }
}

@Composable
private fun EmptyHistory() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.History,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.padding(top = 8.dp))
        Text(
            text = "Historie je prázdná.",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Kontrolu uložíš tlačítkem „Uložit do historie“ na obrazovce Výsledek.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HistoryItem(
    result: ScanResult,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = result.domain,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = result.fullUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                WarningSummary(warningCount = result.warnings.size)
                Text(
                    text = formatHistoryTimestamp(result.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Smazat kontrolu ${result.domain}"
                )
            }
        }
    }
}

// Ikona a text místo samotné barvy – stav je čitelný i pro barvoslepé.
@Composable
private fun WarningSummary(warningCount: Int) {
    val hasWarnings = warningCount > 0
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (hasWarnings) Icons.Filled.Warning else Icons.Filled.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = if (hasWarnings) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = warningCountLabel(warningCount),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

// „Upozornění“ má v češtině stejný tvar pro všechna čísla, stačí rozlišit nulu.
private fun warningCountLabel(count: Int): String =
    if (count == 0) "Bez upozornění" else "Upozornění: $count"

private fun formatHistoryTimestamp(timestamp: Long): String =
    SimpleDateFormat("d. M. yyyy HH:mm", Locale.forLanguageTag("cs-CZ"))
        .format(Date(timestamp))

@Preview(showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    QRGuardTheme {
        HistoryScreen(
            uiState = HistoryUiState(
                isLoading = false,
                items = listOf(
                    ScanResult(
                        id = 1,
                        fullUrl = "http://bit.ly/3xYzAbc",
                        domain = "bit.ly",
                        warnings = listOf(WarningType.INSECURE_HTTP, WarningType.URL_SHORTENER)
                    ),
                    ScanResult(
                        id = 2,
                        fullUrl = "https://www.utb.cz/",
                        domain = "www.utb.cz",
                        warnings = emptyList()
                    )
                )
            ),
            onOpenResult = {},
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HistoryScreenEmptyPreview() {
    QRGuardTheme {
        HistoryScreen(
            uiState = HistoryUiState(isLoading = false),
            onOpenResult = {},
            onDelete = {}
        )
    }
}
