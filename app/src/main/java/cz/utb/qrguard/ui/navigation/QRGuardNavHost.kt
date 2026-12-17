package cz.utb.qrguard.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cz.utb.qrguard.BuildConfig
import cz.utb.qrguard.data.QRGuardDatabase
import cz.utb.qrguard.data.RoomHistoryRepository
import cz.utb.qrguard.data.SharedPreferencesSettingsRepository
import cz.utb.qrguard.network.GoogleSafeBrowsingChecker
import cz.utb.qrguard.ui.screens.HistoryScreen
import cz.utb.qrguard.ui.screens.ResultScreen
import cz.utb.qrguard.ui.screens.SAFE_BROWSING_ADVISORY_URL
import cz.utb.qrguard.ui.screens.ScannerScreen
import cz.utb.qrguard.ui.screens.SettingsScreen
import cz.utb.qrguard.ui.util.copyUrlToClipboard
import cz.utb.qrguard.ui.util.openUrlInBrowser
import cz.utb.qrguard.ui.util.shareUrl
import cz.utb.qrguard.ui.viewmodel.HistoryViewModel
import cz.utb.qrguard.ui.viewmodel.ScanViewModel
import cz.utb.qrguard.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

// Položky dolní navigační lišty (Výsledek není hlavní obrazovka,
// otevírá se ze skeneru nebo z historie).
private data class BottomNavItem(val screen: Screen, val icon: ImageVector)

private val bottomNavItems = listOf(
    BottomNavItem(Screen.Scanner, Icons.Filled.QrCodeScanner),
    BottomNavItem(Screen.History, Icons.Filled.History),
    BottomNavItem(Screen.Settings, Icons.Filled.Settings)
)

// Kořenová komponenta aplikace – Scaffold s dolní lištou a NavHost se čtyřmi obrazovkami.
@Composable
fun QRGuardApp(navController: NavHostController = rememberNavController()) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val settingsRepository = remember(appContext) {
        SharedPreferencesSettingsRepository(appContext)
    }
    val historyRepository = remember(appContext) {
        RoomHistoryRepository(QRGuardDatabase.getInstance(appContext).scanHistoryDao())
    }

    // ViewModely vytvořené mimo NavHost jsou sdílené napříč obrazovkami.
    val scanViewModel: ScanViewModel = viewModel(
        factory = ScanViewModel.factory(
            settingsRepository = settingsRepository,
            historyRepository = historyRepository,
            safeBrowsingChecker = GoogleSafeBrowsingChecker(BuildConfig.SAFE_BROWSING_API_KEY)
        )
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.factory(historyRepository)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(settingsRepository, historyRepository)
    )

    val scanUiState by scanViewModel.uiState.collectAsStateWithLifecycle()
    val historyUiState by historyViewModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val isClearingHistory by settingsViewModel.isClearingHistory.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // Zpráva s tlačítkem „Zpět“. onUndo se zavolá, jen když ho uživatel stiskne.
    fun showMessageWithUndo(message: String, onUndo: () -> Unit) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(message = message, actionLabel = "Zpět")
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    fun openUrlWithFeedback(url: String) {
        if (!openUrlInBrowser(context, url)) {
            showMessage("V zařízení nebyl nalezen žádný prohlížeč.")
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = { QRGuardBottomBar(navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Scanner.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Scanner.route) {
                ScannerScreen(
                    onScanned = { rawValue ->
                        scanViewModel.onQrCodeScanned(rawValue)
                        navController.navigate(Screen.Result.route)
                    }
                )
            }
            composable(Screen.Result.route) {
                ResultScreen(
                    uiState = scanUiState,
                    onlineChecksEnabled = settings.onlineChecksEnabled,
                    safeBrowsingConsentGranted = settings.safeBrowsingConsentGranted,
                    onBack = { navController.popBackStack() },
                    onOpenInBrowser = ::openUrlWithFeedback,
                    onCopyLink = { url ->
                        copyUrlToClipboard(context, url)
                        showMessage("Odkaz zkopírován do schránky.")
                    },
                    onShareLink = { url ->
                        if (!shareUrl(context, url)) {
                            showMessage("Odkaz se nepodařilo sdílet.")
                        }
                    },
                    onSave = {
                        scanViewModel.saveCurrentResult {
                            showMessage("Kontrola uložena do historie.")
                        }
                    },
                    onExpandShortLink = { scanViewModel.expandShortLink() },
                    onCheckSafeBrowsing = { scanViewModel.checkSafeBrowsing() },
                    onGrantConsentAndCheckSafeBrowsing = {
                        scanViewModel.grantConsentAndCheckSafeBrowsing()
                    }
                )
            }
            composable(Screen.History.route) {
                HistoryScreen(
                    uiState = historyUiState,
                    onOpenResult = { result ->
                        scanViewModel.showSavedResult(result)
                        navController.navigate(Screen.Result.route)
                    },
                    onDelete = { result ->
                        historyViewModel.delete(result)
                        scanViewModel.onHistoryItemDeleted(result)
                        showMessageWithUndo("Kontrola ${result.domain} smazána.") {
                            historyViewModel.restore(result)
                            scanViewModel.onHistoryItemRestored(result)
                        }
                    }
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    settings = settings,
                    isClearingHistory = isClearingHistory,
                    onOnlineChecksEnabledChange = settingsViewModel::setOnlineChecksEnabled,
                    onSafeBrowsingConsentChange = settingsViewModel::setSafeBrowsingConsentGranted,
                    onOpenSafeBrowsingAdvisory = {
                        openUrlWithFeedback(SAFE_BROWSING_ADVISORY_URL)
                    },
                    onClearHistory = {
                        settingsViewModel.clearAllHistory {
                            scanViewModel.onHistoryCleared()
                            showMessage("Celá historie byla smazána.")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun QRGuardBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    NavigationBar {
        bottomNavItems.forEach { item ->
            val selected = currentDestination?.hierarchy?.any {
                it.route == item.screen.route
            } == true

            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(item.screen.route) {
                        // Při přepínání záložek nevrstvíme obrazovky na back stack.
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(item.icon, contentDescription = item.screen.title) },
                label = { Text(item.screen.title) }
            )
        }
    }
}
