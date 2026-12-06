package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.HarakatAiRepository
import com.example.ai.configureAppCheck
import com.example.arud.ArudTables
import com.example.data.AuthHelper
import com.example.data.ConnectivityObserver
import com.example.data.SyncRepository
import com.example.data.local.TaqtiDatabase
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FirestoreHistoryRepository
import com.example.ui.AppTab
import com.example.ui.TaqtiViewModel
import com.example.ui.components.IosSolidBottomBar
import com.example.ui.components.KufiScreenBackground
import com.example.ui.components.TaqtiNavigationRail
import com.example.ui.screens.AnalyzerScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TaqtiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure Firebase App Check with launch intent before UI/ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            TaqtiRootApp()
        }
    }
}

@Composable
fun TaqtiRootApp() {
    val viewModel: TaqtiViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = TaqtiDatabase.getInstance(app)
                val prefsRepo = UserPreferencesRepository(app)
                val remoteRepo = FirestoreHistoryRepository(app)
                val syncRepo = SyncRepository(db.analysisDao(), remoteRepo)
                val aiRepo = HarakatAiRepository()
                val connectivity = ConnectivityObserver(app)
                TaqtiViewModel(prefsRepo, syncRepo, aiRepo, connectivity)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isConnected by viewModel.isNetworkConnected.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val analyzerState by viewModel.analyzerState.collectAsStateWithLifecycle()
    val historyItems by viewModel.localHistory.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.historyFilterFavoritesOnly.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    // Silent Google Auto-Sign-In on startup (only when online and not in Offline Mode)
    LaunchedEffect(Unit) {
        if (!prefs.offlineMode && isConnected) {
            AuthHelper.attemptAutoSignIn(context, credentialManager, scope)
        }
    }

    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // BackHandler returns secondary tabs to Analyzer tab
    BackHandler(enabled = selectedTab != AppTab.ANALYZER) {
        viewModel.selectTab(AppTab.ANALYZER)
    }

    val isOfflineEffective = prefs.offlineMode || !isConnected

    TaqtiTheme(
        themeMode = prefs.themeMode,
        palettePreset = prefs.palettePreset,
        customAccentArgb = prefs.customAccentArgb
    ) {
        KufiScreenBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 680.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail) {
                            IosSolidBottomBar(
                                selectedTab = selectedTab,
                                onSelectTab = viewModel::selectTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        if (useNavigationRail) {
                            TaqtiNavigationRail(
                                selectedTab = selectedTab,
                                onSelectTab = viewModel::selectTab
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            when (selectedTab) {
                                AppTab.ANALYZER -> AnalyzerScreen(
                                    state = analyzerState,
                                    themeMode = prefs.themeMode,
                                    isOfflineEffective = isOfflineEffective,
                                    onInputChange = viewModel::onInputTextChange,
                                    onPresetSelected = { idx ->
                                        viewModel.selectPreset(idx, ArudTables.PRESETS[idx])
                                    },
                                    onModeChange = viewModel::setMode,
                                    onIsKitabahChange = viewModel::setIsKitabahInput,
                                    onAnalyzeClick = { viewModel.analyzeCurrent(saveToHistory = true) },
                                    onAiHarakatClick = viewModel::applyAiHarakatAndAnalyze,
                                    onDismissAiNotice = viewModel::dismissAiNotice,
                                    onClearClick = viewModel::clearInput,
                                    onSelectAlternative = viewModel::selectCandidateAlternative,
                                    onReanalyzeManual = viewModel::reanalyzeFromManualKitabah,
                                    onResetManual = viewModel::resetManualKitabah,
                                    onToggleThemeQuick = {
                                        val next = if (prefs.themeMode == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
                                        viewModel.setThemeMode(next)
                                    },
                                    onShowToast = viewModel::showToast
                                )

                                AppTab.HISTORY -> HistoryScreen(
                                    historyItems = historyItems,
                                    searchQuery = searchQuery,
                                    favoritesOnly = favoritesOnly,
                                    currentUser = currentUser,
                                    isOfflineEffective = isOfflineEffective,
                                    cloudSyncState = cloudSyncState,
                                    onSearchQueryChange = viewModel::setHistorySearchQuery,
                                    onToggleFavoritesFilter = viewModel::toggleHistoryFavoritesOnly,
                                    onLoadItem = viewModel::loadHistoryItemIntoAnalyzer,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onDeleteItem = viewModel::deleteHistoryItem,
                                    onSyncNow = viewModel::triggerManualCloudSync,
                                    onGoToAuthSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                                    onShowToast = viewModel::showToast
                                )

                                AppTab.LIBRARY -> LibraryScreen(
                                    onTryPreset = { idx ->
                                        viewModel.selectPreset(idx, ArudTables.PRESETS[idx])
                                        viewModel.selectTab(AppTab.ANALYZER)
                                    }
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    isNetworkConnected = isConnected,
                                    currentUser = currentUser,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onPalettePresetChange = viewModel::setPalettePreset,
                                    onCustomAccentChange = viewModel::setCustomAccent,
                                    onOfflineModeChange = viewModel::setOfflineMode,
                                    onRelaxedZihafChange = viewModel::setRelaxedZihaf,
                                    onSilahHaChange = viewModel::setSilahHa,
                                    onSyncNow = viewModel::triggerManualCloudSync,
                                    onShowToast = viewModel::showToast
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
