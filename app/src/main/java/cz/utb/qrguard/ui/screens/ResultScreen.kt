package cz.utb.qrguard.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cz.utb.qrguard.model.ScanResult
import cz.utb.qrguard.model.WarningType
import cz.utb.qrguard.ui.theme.QRGuardTheme
import cz.utb.qrguard.ui.util.formatScanTimestamp
import cz.utb.qrguard.ui.viewmodel.ExpansionUiState
import cz.utb.qrguard.ui.viewmodel.SafeBrowsingUiState
import cz.utb.qrguard.ui.viewmodel.ScanUiState

const val SAFE_BROWSING_ADVISORY_URL = "https://developers.google.com/safe-browsing/v4/advisory"

// Obrazovka výsledku kontroly. Zobrazuje stav, který připraví ScanViewModel.
@Composable
fun ResultScreen(
    uiState: ScanUiState,
    onlineChecksEnabled: Boolean,
    safeBrowsingConsentGranted: Boolean,
    onBack: () -> Unit,
    onOpenInBrowser: (url: String) -> Unit,
    onCopyLink: (url: String) -> Unit,
    onShareLink: (url: String) -> Unit,
    onSave: () -> Unit,
    onExpandShortLink: () -> Unit,
    onCheckSafeBrowsing: () -> Unit,
    onGrantConsentAndCheckSafeBrowsing: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ResultHeader(onBack = onBack)

        when (uiState) {
            ScanUiState.Idle ->
                Text("Zatím nebyl naskenován žádný QR kód.")

            is ScanUiState.NotWebLink ->
                NotWebLinkContent(
                    rawValue = uiState.rawValue,
                    onScanAgain = onBack
                )

            is ScanUiState.Success ->
                ResultContent(
                    state = uiState,
                    onlineChecksEnabled = onlineChecksEnabled,
                    safeBrowsingConsentGranted = safeBrowsingConsentGranted,
                    onOpenInBrowser = onOpenInBrowser,
                    onCopyLink = onCopyLink,
                    onShareLink = onShareLink,
                    onSave = onSave,
                    onExpandShortLink = onExpandShortLink,
                    onCheckSafeBrowsing = onCheckSafeBrowsing,
                    onGrantConsentAndCheckSafeBrowsing = onGrantConsentAndCheckSafeBrowsing
                )
        }
    }
}

// Srozumitelná zpráva pro QR kód, který neobsahuje webový odkaz.
@Composable
private fun NotWebLinkContent(
    rawValue: String,
    onScanAgain: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "QR kód neobsahuje webový odkaz",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "Aplikace kontroluje pouze odkazy začínající http:// nebo https://.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (rawValue.isNotBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Obsah QR kódu",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = rawValue,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }

    Button(
        onClick = onScanAgain,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Filled.QrCodeScanner,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text("Skenovat znovu")
    }
}

@Composable
private fun ResultHeader(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Zpět"
            )
        }
        Text(
            text = "Výsledek kontroly",
            style = MaterialTheme.typography.headlineSmall
        )
    }
}

@Composable
private fun ResultContent(
    state: ScanUiState.Success,
    onlineChecksEnabled: Boolean,
    safeBrowsingConsentGranted: Boolean,
    onOpenInBrowser: (url: String) -> Unit,
    onCopyLink: (url: String) -> Unit,
    onShareLink: (url: String) -> Unit,
    onSave: () -> Unit,
    onExpandShortLink: () -> Unit,
    onCheckSafeBrowsing: () -> Unit,
    onGrantConsentAndCheckSafeBrowsing: () -> Unit
) {
    val result = state.result
    var showOriginalOpenDialog by rememberSaveable(result.fullUrl) { mutableStateOf(false) }
    var showExpandedOpenDialog by rememberSaveable(result.fullUrl) { mutableStateOf(false) }
    var showSafeBrowsingConsentDialog by rememberSaveable(result.fullUrl) { mutableStateOf(false) }

    val safeBrowsingThreatWarning = if (state.safeBrowsingState is SafeBrowsingUiState.ThreatsFound) {
        listOf("Google Safe Browsing upozorňuje na možné riziko.")
    } else {
        emptyList()
    }
    val originalWarningLabels = result.warnings.map { it.label } + safeBrowsingThreatWarning

    // Doména a celý odkaz
    DomainAndUrlBlock(domain = result.domain, fullUrl = result.fullUrl)

    // Upozornění z lokální analýzy
    WarningsCard(warnings = result.warnings)

    Text(
        text = "Zkontrolováno: ${formatScanTimestamp(result.timestamp)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // Online kontroly (vždy až po stisku tlačítka)
    OnlineChecksSection(
        state = state,
        onlineChecksEnabled = onlineChecksEnabled,
        onExpandShortLink = onExpandShortLink,
        onCheckSafeBrowsingClick = {
            if (safeBrowsingConsentGranted) {
                onCheckSafeBrowsing()
            } else {
                showSafeBrowsingConsentDialog = true
            }
        },
        onOpenExpandedUrl = { targetResult ->
            val targetWarnings = targetResult.warnings.map { it.label } + safeBrowsingThreatWarning
            if (targetWarnings.isNotEmpty()) {
                showExpandedOpenDialog = true
            } else {
                onOpenInBrowser(targetResult.fullUrl)
            }
        },
        onOpenSafeBrowsingAdvisory = { onOpenInBrowser(SAFE_BROWSING_ADVISORY_URL) }
    )

    // Akce – odkaz se otevře až po stisknutí tlačítka (s varovným dialogem při upozorněních)
    Button(
        onClick = {
            if (originalWarningLabels.isNotEmpty()) {
                showOriginalOpenDialog = true
            } else {
                onOpenInBrowser(result.fullUrl)
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text("Otevřít v prohlížeči")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = { onCopyLink(result.fullUrl) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Kopírovat",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        OutlinedButton(
            onClick = { onShareLink(result.fullUrl) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Sdílet",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    OutlinedButton(
        onClick = onSave,
        enabled = !state.isSaved,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (state.isSaved) Icons.Filled.Check else Icons.Filled.Save,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(if (state.isSaved) "Uloženo v historii" else "Uložit do historie")
    }

    if (showOriginalOpenDialog) {
        ConfirmOpenWarningDialog(
            domain = result.domain,
            warningLabels = originalWarningLabels,
            onConfirm = {
                showOriginalOpenDialog = false
                onOpenInBrowser(result.fullUrl)
            },
            onDismiss = { showOriginalOpenDialog = false }
        )
    }

    val expandedTarget = (state.expansionState as? ExpansionUiState.Expanded)?.targetResult
    if (showExpandedOpenDialog && expandedTarget != null) {
        ConfirmOpenWarningDialog(
            domain = expandedTarget.domain,
            warningLabels = expandedTarget.warnings.map { it.label } + safeBrowsingThreatWarning,
            onConfirm = {
                showExpandedOpenDialog = false
                onOpenInBrowser(expandedTarget.fullUrl)
            },
            onDismiss = { showExpandedOpenDialog = false }
        )
    }

    if (showSafeBrowsingConsentDialog) {
        SafeBrowsingConsentDialog(
            onConfirm = {
                showSafeBrowsingConsentDialog = false
                onGrantConsentAndCheckSafeBrowsing()
            },
            onDismiss = { showSafeBrowsingConsentDialog = false }
        )
    }
}

@Composable
private fun DomainAndUrlBlock(domain: String, fullUrl: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Doména",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = domain,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Celý odkaz",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = highlightDomain(
                url = fullUrl,
                domain = domain,
                highlightColor = MaterialTheme.colorScheme.primary
            ),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun OnlineChecksSection(
    state: ScanUiState.Success,
    onlineChecksEnabled: Boolean,
    onExpandShortLink: () -> Unit,
    onCheckSafeBrowsingClick: () -> Unit,
    onOpenExpandedUrl: (ScanResult) -> Unit,
    onOpenSafeBrowsingAdvisory: () -> Unit
) {
    if (!onlineChecksEnabled) {
        Text(
            text = "Online kontroly jsou vypnuté v Nastavení.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Online kontroly",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (WarningType.URL_SHORTENER in state.result.warnings) {
            val isExpanding = state.expansionState is ExpansionUiState.Loading
            FilledTonalButton(
                onClick = onExpandShortLink,
                enabled = !isExpanding,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isExpanding) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Rozbaluji odkaz…")
                } else {
                    Icon(
                        imageVector = Icons.Filled.UnfoldMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Rozbalit odkaz")
                }
            }

            ExpansionStateCard(
                expansionState = state.expansionState,
                onRetry = onExpandShortLink,
                onOpenExpandedUrl = onOpenExpandedUrl
            )
        }

        val isChecking = state.safeBrowsingState is SafeBrowsingUiState.Loading
        FilledTonalButton(
            onClick = onCheckSafeBrowsingClick,
            enabled = !isChecking,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isChecking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Ověřuji odkaz…")
            } else {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Ověřit online (Safe Browsing)")
            }
        }

        SafeBrowsingStateCard(
            safeBrowsingState = state.safeBrowsingState,
            onRetry = onCheckSafeBrowsingClick,
            onOpenAdvisory = onOpenSafeBrowsingAdvisory
        )
    }
}

@Composable
private fun ExpansionStateCard(
    expansionState: ExpansionUiState,
    onRetry: () -> Unit,
    onOpenExpandedUrl: (ScanResult) -> Unit
) {
    when (expansionState) {
        ExpansionUiState.Idle,
        ExpansionUiState.Loading -> Unit

        is ExpansionUiState.Expanded -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Rozbalený cílový odkaz",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (expansionState.chain.size > 2) {
                        Text(
                            text = "Počet přesměrování mezi zkracovači: ${expansionState.chain.size - 1}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    DomainAndUrlBlock(
                        domain = expansionState.targetResult.domain,
                        fullUrl = expansionState.targetResult.fullUrl
                    )
                    WarningsCard(warnings = expansionState.targetResult.warnings)
                    OutlinedButton(
                        onClick = { onOpenExpandedUrl(expansionState.targetResult) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Otevřít cílový odkaz")
                    }
                }
            }
        }

        ExpansionUiState.NoInternet ->
            OnlineErrorCard(
                icon = Icons.Filled.WifiOff,
                title = "Bez připojení k internetu",
                message = "Zkrácený odkaz nelze bez připojení rozbalit.",
                onRetry = onRetry
            )

        is ExpansionUiState.Error ->
            OnlineErrorCard(
                icon = Icons.Filled.ErrorOutline,
                title = "Rozbalení se nepodařilo",
                message = expansionState.message,
                onRetry = onRetry
            )
    }
}

@Composable
private fun SafeBrowsingStateCard(
    safeBrowsingState: SafeBrowsingUiState,
    onRetry: () -> Unit,
    onOpenAdvisory: () -> Unit
) {
    when (safeBrowsingState) {
        SafeBrowsingUiState.Idle,
        SafeBrowsingUiState.Loading -> Unit

        is SafeBrowsingUiState.NoThreatsFound -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Google adresu nemá na seznamu hrozeb",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    // Aplikace ani po Safe Browsing kontrole nesmí tvrdit, že je odkaz bezpečný.
                    Text(
                        text = "To neznamená, že je odkaz bezpečný. Nové podvodné stránky na seznamu ještě nemusí být.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    AdvisoryLink(onClick = onOpenAdvisory)
                }
            }
        }

        is SafeBrowsingUiState.ThreatsFound -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Google upozorňuje na možné riziko",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    safeBrowsingState.threatTypes.forEach { threat ->
                        Text(
                            text = "• ${formatThreatType(threat)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Text(
                        text = "Stránka byla nahlášena jako potenciálně nebezpečná. Otevření nedoporučujeme.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    AdvisoryLink(onClick = onOpenAdvisory)
                }
            }
        }

        SafeBrowsingUiState.NotConfigured ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Online ověření není aktivní",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Klient Google Safe Browsing nebo API klíč zatím není v aplikaci nastaven.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

        SafeBrowsingUiState.NoInternet ->
            OnlineErrorCard(
                icon = Icons.Filled.WifiOff,
                title = "Bez připojení k internetu",
                message = "Pro online ověření je potřeba připojení k síti.",
                onRetry = onRetry
            )

        is SafeBrowsingUiState.Error ->
            OnlineErrorCard(
                icon = Icons.Filled.ErrorOutline,
                title = "Ověření se nepodařilo",
                message = safeBrowsingState.message,
                onRetry = onRetry
            )
    }
}

@Composable
private fun AdvisoryLink(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = "Advisory provided by Google",
            style = MaterialTheme.typography.bodySmall,
            textDecoration = TextDecoration.Underline
        )
    }
}

@Composable
private fun OnlineErrorCard(
    icon: ImageVector,
    title: String,
    message: String,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(
                onClick = onRetry,
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Zkusit znovu")
            }
        }
    }
}

@Composable
private fun SafeBrowsingConsentDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Souhlas s online ověřením") },
        text = {
            Text(
                "Pro ověření přes Google Safe Browsing se kontrolovaná adresa odešle Googlu až po stisknutí tlačítka. " +
                    "Výsledek nezaručuje, že je odkaz bezpečný. Souhlas můžete kdykoli odvolat v Nastavení."
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Souhlasím a ověřit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Zrušit")
            }
        }
    )
}

@Composable
private fun ConfirmOpenWarningDialog(
    domain: String,
    warningLabels: List<String>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Opravdu otevřít odkaz?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Odkaz má ${warningLabels.size} upozornění. Opravdu ho chcete otevřít?")
                Text(
                    text = "Doména: $domain",
                    fontWeight = FontWeight.Bold
                )
                warningLabels.forEach { label ->
                    Text(
                        text = "• $label",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Přesto otevřít")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Zrušit")
            }
        }
    )
}

@Composable
private fun WarningsCard(warnings: List<WarningType>) {
    val hasWarnings = warnings.isNotEmpty()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (hasWarnings) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        } else {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasWarnings) {
                Text(
                    text = "Nalezená upozornění (${warnings.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                warnings.forEach { warning ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(warning.label)
                    }
                }
            } else {
                // Aplikace nikdy netvrdí, že je odkaz bezpečný.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Bez zjištěných varovných znaků",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "To neznamená, že je odkaz bezpečný. Před otevřením ho zkontrolujte.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

private fun formatThreatType(threatType: String): String = when (threatType.uppercase()) {
    "MALWARE" -> "Škodlivý software (malware)"
    "SOCIAL_ENGINEERING" -> "Podvodná stránka (phishing)"
    "UNWANTED_SOFTWARE" -> "Nevyžádaný software"
    "POTENTIALLY_HARMFUL_APPLICATION" -> "Potenciálně škodlivá aplikace"
    else -> threatType
}

// Zvýrazní doménu uvnitř celého odkazu (tučně a barvou).
private fun highlightDomain(
    url: String,
    domain: String,
    highlightColor: Color
): AnnotatedString {
    val start = url.indexOf(domain, ignoreCase = true)
    if (domain.isEmpty() || start < 0) return AnnotatedString(url)

    val end = start + domain.length
    return buildAnnotatedString {
        append(url.substring(0, start))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = highlightColor)) {
            append(url.substring(start, end))
        }
        append(url.substring(end))
    }
}

// Ukázková data pro náhledy v Android Studiu
private val previewWithWarnings = ScanResult(
    fullUrl = "http://bit.ly/3xYzAbc?utm_source=qr",
    domain = "bit.ly",
    warnings = listOf(WarningType.INSECURE_HTTP, WarningType.URL_SHORTENER)
)

private val previewWithoutWarnings = ScanResult(
    fullUrl = "https://www.utb.cz/studenti/rozvrh",
    domain = "www.utb.cz",
    warnings = emptyList()
)

private val previewExpandedTarget = ScanResult(
    fullUrl = "http://192.168.0.1/login",
    domain = "192.168.0.1",
    warnings = listOf(WarningType.INSECURE_HTTP, WarningType.IP_ADDRESS)
)

@Preview(showBackground = true, name = "S upozorněními")
@Composable
private fun ResultScreenWarningsPreview() {
    QRGuardTheme {
        ResultScreen(
            uiState = ScanUiState.Success(previewWithWarnings),
            onlineChecksEnabled = true,
            safeBrowsingConsentGranted = false,
            onBack = {},
            onOpenInBrowser = {},
            onCopyLink = {},
            onShareLink = {},
            onSave = {},
            onExpandShortLink = {},
            onCheckSafeBrowsing = {},
            onGrantConsentAndCheckSafeBrowsing = {}
        )
    }
}

@Preview(showBackground = true, name = "Bez upozornění")
@Composable
private fun ResultScreenNoWarningsPreview() {
    QRGuardTheme {
        ResultScreen(
            uiState = ScanUiState.Success(previewWithoutWarnings),
            onlineChecksEnabled = true,
            safeBrowsingConsentGranted = true,
            onBack = {},
            onOpenInBrowser = {},
            onCopyLink = {},
            onShareLink = {},
            onSave = {},
            onExpandShortLink = {},
            onCheckSafeBrowsing = {},
            onGrantConsentAndCheckSafeBrowsing = {}
        )
    }
}

@Preview(showBackground = true, name = "Rozbalený zkracovač + Safe Browsing")
@Composable
private fun ResultScreenExpandedAndSafeBrowsingPreview() {
    QRGuardTheme {
        ResultScreen(
            uiState = ScanUiState.Success(
                result = previewWithWarnings,
                expansionState = ExpansionUiState.Expanded(
                    targetResult = previewExpandedTarget,
                    chain = listOf(
                        previewWithWarnings.fullUrl,
                        "https://tinyurl.com/abc",
                        previewExpandedTarget.fullUrl
                    )
                ),
                safeBrowsingState = SafeBrowsingUiState.NoThreatsFound(previewExpandedTarget.fullUrl)
            ),
            onlineChecksEnabled = true,
            safeBrowsingConsentGranted = true,
            onBack = {},
            onOpenInBrowser = {},
            onCopyLink = {},
            onShareLink = {},
            onSave = {},
            onExpandShortLink = {},
            onCheckSafeBrowsing = {},
            onGrantConsentAndCheckSafeBrowsing = {}
        )
    }
}

@Preview(showBackground = true, name = "Safe Browsing hrozba")
@Composable
private fun ResultScreenThreatsPreview() {
    QRGuardTheme {
        ResultScreen(
            uiState = ScanUiState.Success(
                result = previewWithoutWarnings,
                safeBrowsingState = SafeBrowsingUiState.ThreatsFound(
                    checkedUrl = previewWithoutWarnings.fullUrl,
                    threatTypes = listOf("SOCIAL_ENGINEERING", "MALWARE")
                )
            ),
            onlineChecksEnabled = true,
            safeBrowsingConsentGranted = true,
            onBack = {},
            onOpenInBrowser = {},
            onCopyLink = {},
            onShareLink = {},
            onSave = {},
            onExpandShortLink = {},
            onCheckSafeBrowsing = {},
            onGrantConsentAndCheckSafeBrowsing = {}
        )
    }
}

@Preview(showBackground = true, name = "Online kontroly – chyby")
@Composable
private fun ResultScreenOnlineErrorsPreview() {
    QRGuardTheme {
        ResultScreen(
            uiState = ScanUiState.Success(
                result = previewWithWarnings,
                expansionState = ExpansionUiState.NoInternet,
                safeBrowsingState = SafeBrowsingUiState.Error("Server vrátil chybu 429 (překročen limit).")
            ),
            onlineChecksEnabled = true,
            safeBrowsingConsentGranted = true,
            onBack = {},
            onOpenInBrowser = {},
            onCopyLink = {},
            onShareLink = {},
            onSave = {},
            onExpandShortLink = {},
            onCheckSafeBrowsing = {},
            onGrantConsentAndCheckSafeBrowsing = {}
        )
    }
}

@Preview(showBackground = true, name = "Prázdný stav")
@Composable
private fun ResultScreenEmptyPreview() {
    QRGuardTheme {
        ResultScreen(
            uiState = ScanUiState.Idle,
            onlineChecksEnabled = true,
            safeBrowsingConsentGranted = false,
            onBack = {},
            onOpenInBrowser = {},
            onCopyLink = {},
            onShareLink = {},
            onSave = {},
            onExpandShortLink = {},
            onCheckSafeBrowsing = {},
            onGrantConsentAndCheckSafeBrowsing = {}
        )
    }
}

@Preview(showBackground = true, name = "Není webový odkaz")
@Composable
private fun ResultScreenNotWebLinkPreview() {
    QRGuardTheme {
        ResultScreen(
            uiState = ScanUiState.NotWebLink("WIFI:S:MojeSit;T:WPA;P:tajneheslo;;"),
            onlineChecksEnabled = true,
            safeBrowsingConsentGranted = false,
            onBack = {},
            onOpenInBrowser = {},
            onCopyLink = {},
            onShareLink = {},
            onSave = {},
            onExpandShortLink = {},
            onCheckSafeBrowsing = {},
            onGrantConsentAndCheckSafeBrowsing = {}
        )
    }
}

@Preview(showBackground = true, name = "Dialog před otevřením")
@Composable
private fun ConfirmOpenWarningDialogPreview() {
    QRGuardTheme {
        ConfirmOpenWarningDialog(
            domain = previewWithWarnings.domain,
            warningLabels = previewWithWarnings.warnings.map { it.label },
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@Preview(showBackground = true, name = "Dialog souhlasu Safe Browsing")
@Composable
private fun SafeBrowsingConsentDialogPreview() {
    QRGuardTheme {
        SafeBrowsingConsentDialog(
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Tmavý režim – s upozorněními"
)
@Composable
private fun ResultScreenDarkPreview() {
    QRGuardTheme {
        ResultScreen(
            uiState = ScanUiState.Success(previewWithWarnings),
            onlineChecksEnabled = true,
            safeBrowsingConsentGranted = false,
            onBack = {},
            onOpenInBrowser = {},
            onCopyLink = {},
            onShareLink = {},
            onSave = {},
            onExpandShortLink = {},
            onCheckSafeBrowsing = {},
            onGrantConsentAndCheckSafeBrowsing = {}
        )
    }
}
