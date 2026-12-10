package cz.utb.qrguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cz.utb.qrguard.data.AppSettings
import cz.utb.qrguard.ui.theme.QRGuardTheme

// Obrazovka Nastavení – vypnutí online kontrol, správa souhlasu a smazání celé historie.
@Composable
fun SettingsScreen(
    settings: AppSettings,
    isClearingHistory: Boolean,
    onOnlineChecksEnabledChange: (Boolean) -> Unit,
    onSafeBrowsingConsentChange: (Boolean) -> Unit,
    onOpenSafeBrowsingAdvisory: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearHistoryDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Nastavení",
            style = MaterialTheme.typography.headlineSmall
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsSwitchRow(
                    title = "Povolit online kontroly",
                    subtitle = "Umožní ruční rozbalení zkracovačů a ověření odkazu přes Google Safe Browsing. Žádná kontrola neprobíhá automaticky.",
                    checked = settings.onlineChecksEnabled,
                    onCheckedChange = onOnlineChecksEnabledChange
                )

                HorizontalDivider()

                SettingsSwitchRow(
                    title = "Souhlas s Google Safe Browsing",
                    subtitle = "Při ručním spuštění online ověření se kontrolovaná adresa odešle službě Google Safe Browsing k porovnání se seznamem hrozeb. Výsledek nezaručuje bezpečnost stránky.",
                    checked = settings.safeBrowsingConsentGranted,
                    onCheckedChange = onSafeBrowsingConsentChange
                )

                TextButton(onClick = onOpenSafeBrowsingAdvisory) {
                    Text("Informace o službě Google Safe Browsing")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Historie kontrol",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Trvale odstraní všechny uložené záznamy kontrol z tohoto zařízení.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { showClearHistoryDialog = true },
                    enabled = !isClearingHistory,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isClearingHistory) "Mažu historii…" else "Smazat celou historii")
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        ClearHistoryConfirmationDialog(
            onConfirm = {
                showClearHistoryDialog = false
                onClearHistory()
            },
            onDismiss = { showClearHistoryDialog = false }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ClearHistoryConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Smazat celou historii?") },
        text = {
            Text("Tato akce trvale odstraní všechny uložené kontroly. Nelze ji vrátit zpět.")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Smazat vše")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Zrušit")
            }
        }
    )
}

@Preview(showBackground = true, name = "Výchozí nastavení")
@Composable
private fun SettingsScreenDefaultPreview() {
    QRGuardTheme {
        SettingsScreen(
            settings = AppSettings(onlineChecksEnabled = true, safeBrowsingConsentGranted = true),
            isClearingHistory = false,
            onOnlineChecksEnabledChange = {},
            onSafeBrowsingConsentChange = {},
            onOpenSafeBrowsingAdvisory = {},
            onClearHistory = {}
        )
    }
}

@Preview(showBackground = true, name = "Online kontroly vypnuté")
@Composable
private fun SettingsScreenDisabledPreview() {
    QRGuardTheme {
        SettingsScreen(
            settings = AppSettings(onlineChecksEnabled = false, safeBrowsingConsentGranted = false),
            isClearingHistory = false,
            onOnlineChecksEnabledChange = {},
            onSafeBrowsingConsentChange = {},
            onOpenSafeBrowsingAdvisory = {},
            onClearHistory = {}
        )
    }
}

@Preview(showBackground = true, name = "Dialog smazání historie")
@Composable
private fun ClearHistoryConfirmationDialogPreview() {
    QRGuardTheme {
        ClearHistoryConfirmationDialog(
            onConfirm = {},
            onDismiss = {}
        )
    }
}
