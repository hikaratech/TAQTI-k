package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.HarakatAiRepository
import com.example.arud.ArudAnalyzer
import com.example.arud.ArudTables
import com.example.arud.BaytAnalysisResult
import com.example.arud.PresetPoem
import com.example.data.AuthHelper
import com.example.data.ConnectivityObserver
import com.example.data.SyncRepository
import com.example.data.local.AnalysisEntity
import com.example.data.local.PalettePreset
import com.example.data.local.SyncState
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    ANALYZER("Taqti'"),
    HISTORY("Riwayat"),
    LIBRARY("Pustaka"),
    SETTINGS("Pengaturan")
}

sealed interface AiHarakatState {
    data object Idle : AiHarakatState
    data object Loading : AiHarakatState
    data class Success(val note: String) : AiHarakatState
    data class Error(val message: String) : AiHarakatState
}

sealed interface CloudSyncUiState {
    data object Idle : CloudSyncUiState
    data object Syncing : CloudSyncUiState
    data class Synced(val message: String) : CloudSyncUiState
    data object OfflinePaused : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

data class AnalyzerUiState(
    val inputText: String = "${ArudTables.PRESETS[0].sadr} * ${ArudTables.PRESETS[0].ajuz}",
    val mode: String = "bayt",
    val isKitabahInput: Boolean = false,
    val selectedPresetIndex: Int = 0,
    val results: List<BaytAnalysisResult> = emptyList(),
    val needsHarakatWarning: Boolean = false,
    val aiHarakatState: AiHarakatState = AiHarakatState.Idle,
    val aiHarakatApplied: Boolean = false,
    val lastSavedRecordId: String? = null
)

class TaqtiViewModel(
    private val prefsRepo: UserPreferencesRepository,
    private val syncRepo: SyncRepository,
    private val harakatAiRepo: HarakatAiRepository,
    private val connectivityObserver: ConnectivityObserver
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences()
        )

    val isNetworkConnected: StateFlow<Boolean> = connectivityObserver.isConnectedFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = connectivityObserver.isCurrentlyConnected()
        )

    val currentUser: StateFlow<FirebaseUser?> = AuthHelper.authStateFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = com.google.firebase.Firebase.auth.currentUser
        )

    val localHistory: StateFlow<List<AnalysisEntity>> = syncRepo.observeLocalHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _selectedTab = MutableStateFlow(AppTab.ANALYZER)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _analyzerState = MutableStateFlow(AnalyzerUiState())
    val analyzerState: StateFlow<AnalyzerUiState> = _analyzerState.asStateFlow()

    private val _cloudSyncState = MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.Idle)
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    private val _historyFilterFavoritesOnly = MutableStateFlow(false)
    val historyFilterFavoritesOnly: StateFlow<Boolean> = _historyFilterFavoritesOnly.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var cloudSyncJob: Job? = null

    init {
        analyzeCurrent(saveToHistory = false)
        observeCloudSyncPipeline()
    }

    private fun observeCloudSyncPipeline() {
        viewModelScope.launch {
            combine(currentUser, preferences, isNetworkConnected) { user, prefs, connected ->
                Triple(user, prefs.offlineMode, connected)
            }.collectLatest { (user, offlineMode, connected) ->
                cloudSyncJob?.cancel()
                if (user == null) {
                    _cloudSyncState.value = CloudSyncUiState.Idle
                    return@collectLatest
                }
                if (offlineMode || !connected) {
                    _cloudSyncState.value = CloudSyncUiState.OfflinePaused
                    return@collectLatest
                }
                val uid = user.uid
                if (uid.isBlank()) return@collectLatest

                cloudSyncJob = launch {
                    _cloudSyncState.value = CloudSyncUiState.Syncing
                    syncRepo.pushPendingToCloud(uid)
                    syncRepo.observeCloudHistory(uid)
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            Log.w(TAG, "Cloud sync stream error", rootError)
                            _cloudSyncState.value = CloudSyncUiState.Error(
                                rootError.localizedMessage ?: "Sinkronisasi cloud terganggu"
                            )
                        }
                        .collect { cloudDocs ->
                            syncRepo.mergeCloudSnapshots(uid, cloudDocs)
                            _cloudSyncState.value = CloudSyncUiState.Synced(
                                "Tersinkronisasi (${cloudDocs.size} data cloud)"
                            )
                        }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun onInputTextChange(text: String) {
        _analyzerState.update {
            it.copy(
                inputText = text,
                selectedPresetIndex = -1,
                needsHarakatWarning = ArudAnalyzer.needsHarakatWarning(text)
            )
        }
    }

    fun selectPreset(index: Int, preset: PresetPoem) {
        val text = "${preset.sadr} * ${preset.ajuz}"
        _analyzerState.update {
            it.copy(
                inputText = text,
                mode = "bayt",
                isKitabahInput = false,
                selectedPresetIndex = index,
                aiHarakatState = AiHarakatState.Idle,
                aiHarakatApplied = false
            )
        }
        analyzeCurrent(saveToHistory = true)
    }

    fun setMode(mode: String) {
        _analyzerState.update { it.copy(mode = mode) }
        if (_analyzerState.value.inputText.isNotBlank()) {
            analyzeCurrent(saveToHistory = false)
        }
    }

    fun setIsKitabahInput(isKitabah: Boolean) {
        _analyzerState.update { it.copy(isKitabahInput = isKitabah) }
        if (_analyzerState.value.inputText.isNotBlank()) {
            analyzeCurrent(saveToHistory = false)
        }
    }

    fun clearInput() {
        _analyzerState.update {
            AnalyzerUiState(
                inputText = "",
                mode = it.mode,
                isKitabahInput = it.isKitabahInput,
                selectedPresetIndex = -1
            )
        }
    }

    fun applyAiHarakatAndAnalyze() {
        val current = _analyzerState.value
        val rawText = current.inputText.trim()
        if (rawText.isEmpty()) {
            showToast("Masukkan teks Arab terlebih dahulu.")
            return
        }
        val prefs = preferences.value
        if (prefs.offlineMode || !isNetworkConnected.value) {
            _analyzerState.update {
                it.copy(
                    aiHarakatState = AiHarakatState.Error(
                        "Mode offline aktif atau tidak ada koneksi internet. Matikan Mode Offline untuk menggunakan Harakat AI."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _analyzerState.update { it.copy(aiHarakatState = AiHarakatState.Loading) }
            val result = harakatAiRepo.addHarakat(rawText)
            result.onSuccess { harakatRes ->
                _analyzerState.update {
                    it.copy(
                        inputText = harakatRes.vocalizedText,
                        isKitabahInput = false,
                        aiHarakatState = AiHarakatState.Success(harakatRes.note),
                        aiHarakatApplied = true,
                        needsHarakatWarning = ArudAnalyzer.needsHarakatWarning(harakatRes.vocalizedText)
                    )
                }
                analyzeCurrent(saveToHistory = true)
            }.onFailure { err ->
                _analyzerState.update {
                    it.copy(
                        aiHarakatState = AiHarakatState.Error(
                            err.localizedMessage ?: "Gagal menambahkan harakat AI."
                        )
                    )
                }
            }
        }
    }

    fun dismissAiNotice() {
        _analyzerState.update { it.copy(aiHarakatState = AiHarakatState.Idle) }
    }

    fun analyzeCurrent(saveToHistory: Boolean = true) {
        val state = _analyzerState.value
        val prefs = preferences.value
        val text = state.inputText.trim()
        if (text.isEmpty()) {
            _analyzerState.update { it.copy(results = emptyList(), needsHarakatWarning = false) }
            return
        }
        val warn = ArudAnalyzer.needsHarakatWarning(text)
        val baits = ArudAnalyzer.parseInput(text, state.mode).take(40)
        val analyzed = baits.map { lines ->
            ArudAnalyzer.analyzeLines(
                lines = lines,
                mode = state.mode,
                relaxed = prefs.relaxedZihaf,
                silah = prefs.silahHa,
                isKitabah = state.isKitabahInput
            )
        }
        _analyzerState.update {
            it.copy(
                results = analyzed,
                needsHarakatWarning = warn
            )
        }
        if (saveToHistory && analyzed.isNotEmpty()) {
            saveResultsToHistory(text, state.mode, state.aiHarakatApplied, analyzed)
        }
    }

    fun selectCandidateAlternative(baytIndex: Int, candidateIndex: Int) {
        _analyzerState.update { state ->
            val updated = state.results.mapIndexed { idx, res ->
                if (idx == baytIndex) res.copy(selectedIndex = candidateIndex) else res
            }
            state.copy(results = updated)
        }
    }

    fun reanalyzeFromManualKitabah(baytIndex: Int, kitabahLines: List<String>) {
        val cleaned = kitabahLines.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return
        val prefs = preferences.value
        val state = _analyzerState.value
        val newRes = ArudAnalyzer.analyzeLines(
            lines = cleaned,
            mode = state.mode,
            relaxed = prefs.relaxedZihaf,
            silah = prefs.silahHa,
            isKitabah = true
        )
        _analyzerState.update { st ->
            val updated = st.results.mapIndexed { idx, old ->
                if (idx == baytIndex) newRes.copy(lines = old.lines) else old
            }
            st.copy(results = updated)
        }
    }

    fun resetManualKitabah(baytIndex: Int) {
        val state = _analyzerState.value
        val prefs = preferences.value
        val target = state.results.getOrNull(baytIndex) ?: return
        val restored = ArudAnalyzer.analyzeLines(
            lines = target.lines,
            mode = state.mode,
            relaxed = prefs.relaxedZihaf,
            silah = prefs.silahHa,
            isKitabah = state.isKitabahInput
        )
        _analyzerState.update { st ->
            val updated = st.results.mapIndexed { idx, old ->
                if (idx == baytIndex) restored else old
            }
            st.copy(results = updated)
        }
    }

    private fun saveResultsToHistory(
        rawText: String,
        mode: String,
        aiUsed: Boolean,
        results: List<BaytAnalysisResult>
    ) {
        val first = results.firstOrNull() ?: return
        val cand = first.selectedCandidate
        val kitSummary = cand?.sides?.joinToString(" * ") { it.kitabahText }
            ?: first.defaultKitabah.joinToString(" * ")
        val ramzSummary = cand?.sides?.joinToString("  |  ") { it.ramzArabic }
            ?: first.defaultRamzArabic.joinToString("  |  ")
        val tafSummary = cand?.sides?.joinToString("  /  ") { it.tafilahText } ?: "-"
        val qafSummary = cand?.qafiyah?.let { "${it.rawi} (${it.type})" } ?: "-"

        val uid = currentUser.value?.uid
        val canSync = uid != null && !preferences.value.offlineMode && isNetworkConnected.value

        viewModelScope.launch {
            val res = syncRepo.saveAnalysis(
                userId = uid,
                canSyncCloud = canSync,
                inputText = rawText,
                harakatText = rawText,
                aiHarakatUsed = aiUsed,
                mode = mode,
                bahrArabic = cand?.bahr?.ar ?: "؟",
                bahrTranslit = cand?.bahr?.translit ?: "Belum cocok",
                variantLabel = cand?.variant?.lab ?: "-",
                arudLabel = cand?.arudName ?: "-",
                darbLabel = cand?.darbName ?: "-",
                ramzSummary = ramzSummary,
                kitabahSummary = kitSummary,
                tafilahSummary = tafSummary,
                qafiyahSummary = qafSummary,
                matched = cand != null,
                baytCount = results.size
            )
            res.onSuccess { saved ->
                _analyzerState.update { it.copy(lastSavedRecordId = saved.id) }
            }
        }
    }

    fun loadHistoryItemIntoAnalyzer(item: AnalysisEntity) {
        _analyzerState.update {
            it.copy(
                inputText = item.harakatText,
                mode = item.mode,
                isKitabahInput = false,
                selectedPresetIndex = -1,
                aiHarakatApplied = item.aiHarakatUsed,
                aiHarakatState = AiHarakatState.Idle
            )
        }
        analyzeCurrent(saveToHistory = false)
        _selectedTab.value = AppTab.ANALYZER
    }

    fun toggleFavorite(id: String) {
        val uid = currentUser.value?.uid
        val canSync = uid != null && !preferences.value.offlineMode && isNetworkConnected.value
        viewModelScope.launch {
            syncRepo.toggleFavorite(id, uid, canSync)
        }
    }

    fun deleteHistoryItem(id: String) {
        val uid = currentUser.value?.uid
        val canSync = uid != null && !preferences.value.offlineMode && isNetworkConnected.value
        viewModelScope.launch {
            syncRepo.deleteAnalysis(id, uid, canSync)
            showToast("Riwayat dihapus")
        }
    }

    fun triggerManualCloudSync() {
        val uid = currentUser.value?.uid
        if (uid == null) {
            showToast("Masuk dengan Google terlebih dahulu untuk sinkronisasi cloud.")
            return
        }
        if (preferences.value.offlineMode) {
            showToast("Matikan Mode Offline untuk menyinkronkan ke cloud.")
            return
        }
        if (!isNetworkConnected.value) {
            showToast("Tidak ada koneksi internet.")
            return
        }
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncUiState.Syncing
            val res = syncRepo.pushPendingToCloud(uid)
            res.onSuccess { count ->
                _cloudSyncState.value = CloudSyncUiState.Synced("Sinkronisasi selesai ($count diperbarui)")
                showToast("Sinkronisasi cloud berhasil")
            }.onFailure { err ->
                _cloudSyncState.value = CloudSyncUiState.Error(err.localizedMessage ?: "Gagal sinkronisasi")
                showToast("Gagal sinkronisasi: ${err.localizedMessage}")
            }
        }
    }

    fun setHistorySearchQuery(q: String) {
        _historySearchQuery.value = q
    }

    fun toggleHistoryFavoritesOnly() {
        _historyFilterFavoritesOnly.update { !it }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setPalettePreset(preset: PalettePreset) {
        viewModelScope.launch { prefsRepo.setPalettePreset(preset) }
    }

    fun setCustomAccent(argb: Long) {
        viewModelScope.launch { prefsRepo.setCustomAccent(argb) }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setOfflineMode(enabled)
            showToast(if (enabled) "Mode Offline diaktifkan" else "Mode Online diaktifkan")
        }
    }

    fun setRelaxedZihaf(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setRelaxedZihaf(enabled)
            if (_analyzerState.value.inputText.isNotBlank()) analyzeCurrent(saveToHistory = false)
        }
    }

    fun setSilahHa(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSilahHa(enabled)
            if (_analyzerState.value.inputText.isNotBlank()) analyzeCurrent(saveToHistory = false)
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun pendingSyncCount(items: List<AnalysisEntity>): Int =
        items.count { it.syncState == SyncState.LOCAL_ONLY || it.syncState == SyncState.PENDING_SYNC }

    private companion object {
        const val TAG = "TaqtiViewModel"
    }
}
