package  io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.sync.SyncFeatureState
import io.github.arseniishub.kanjidojo.core.sync.SyncManager
import io.github.arseniishub.kanjidojo.core.sync.SyncState
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesDefaultHomeTab

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    viewModelScope: CoroutineScope,
    private val appPreferences: PreferencesContract.AppPreferences,
    private val syncManager: SyncManager
) : HomeScreenContract.ViewModel {

    // Loaded asynchronously so the constructor never blocks on DataStore I/O;
    // stays null until loaded (HomeScreen waits for it).
    private val _defaultTab = MutableStateFlow<HomeScreenTab?>(null)
    override val defaultTab: StateFlow<HomeScreenTab?> = _defaultTab

    private val _syncIconState = MutableStateFlow(SyncIconState())
    override val syncIconState: StateFlow<SyncIconState> = _syncIconState

    init {

        viewModelScope.launch {
            _defaultTab.value = try {
                when (appPreferences.defaultHomeTab.get()) {
                    PreferencesDefaultHomeTab.GeneralDashboard -> HomeScreenTab.GeneralDashboard
                    PreferencesDefaultHomeTab.Letters -> HomeScreenTab.LettersDashboard
                    PreferencesDefaultHomeTab.Vocab -> HomeScreenTab.VocabDashboard
                }
            } catch (e: Exception) {
                Logger.d("Default home tab load failed [$e]")
                HomeScreenTab.GeneralDashboard
            }
        }

        syncManager.state
            .flatMapLatest { it.toSyncIconStateFlow() }
            .onEach {
                Logger.d("syncIconState[$it]")
                _syncIconState.value = it
            }
            .launchIn(viewModelScope)

    }

    override fun trySync(): Boolean {
        when (val syncState = syncManager.state.value) {
            SyncFeatureState.Disabled,
            SyncFeatureState.Loading,
            is SyncFeatureState.Error -> return false

            is SyncFeatureState.Enabled -> {
                syncState.sync()
                return true
            }
        }
    }

    private fun SyncFeatureState.toSyncIconStateFlow(): Flow<SyncIconState> {
        return when (this) {
            SyncFeatureState.Disabled -> flowOf(SyncIconState())
            SyncFeatureState.Loading -> flowOf(SyncIconState(true))
            is SyncFeatureState.Error -> flowOf(SyncIconState(false, SyncIconIndicator.Error))
            is SyncFeatureState.Enabled -> toSyncIconStateFlow()
        }
    }

    private fun SyncFeatureState.Enabled.toSyncIconStateFlow(): Flow<SyncIconState> {
        return state.flatMapLatest {
            when (it) {
                SyncState.Refreshing,
                SyncState.Uploading,
                SyncState.Downloading -> flowOf(SyncIconState(true))

                is SyncState.TrackingChanges -> it.uploadAvailable.map { uploadAvailable ->
                    SyncIconState(
                        loading = false,
                        indicator = when {
                            uploadAvailable -> SyncIconIndicator.PendingUpload
                            else -> SyncIconIndicator.UpToDate
                        }
                    )
                }

                SyncState.Canceled -> flowOf(SyncIconState(false, SyncIconIndicator.Canceled))
                is SyncState.Conflict -> flowOf(SyncIconState(false, SyncIconIndicator.Disabled))
                is SyncState.Error -> flowOf(SyncIconState(false, SyncIconIndicator.Error))
            }
        }
    }

}