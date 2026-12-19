package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import io.github.arseniishub.kanjidojo.core.sync.SyncFeatureState
import io.github.arseniishub.kanjidojo.core.sync.SyncManager
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveOAuthClient
import io.github.arseniishub.kanjidojo.core.sync.use_case.GetLocalSyncDataInfoUseCase
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync.SyncScreenContract.ScreenState


class SyncScreenViewModel(
    private val coroutineScope: CoroutineScope,
    private val syncManager: SyncManager,
    private val appPreferences: PreferencesContract.AppPreferences,
    private val getLocalSyncDataInfoUseCase: GetLocalSyncDataInfoUseCase,
    private val driveOAuthClient: DriveOAuthClient
) : SyncScreenContract.ViewModel {

    private val _state = MutableStateFlow<ScreenState>(ScreenState.Loading)
    override val state: StateFlow<ScreenState> = _state

    init {
        screenStateFlow()
            .onEach { _state.value = it }
            .launchIn(coroutineScope)
    }

    override fun sync() {
        when (val syncState = syncManager.state.value) {
            is SyncFeatureState.Enabled -> syncState.sync()
            else -> Unit
        }
    }

    override fun refresh() {
        when (val syncState = syncManager.state.value) {
            is SyncFeatureState.Enabled -> syncState.refresh()
            else -> Unit
        }
    }

    override fun connectDrive() {
        driveOAuthClient.startAuthFlow()
    }

    override fun disconnect() {
        coroutineScope.launch {
            driveOAuthClient.disconnect()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun screenStateFlow(): Flow<ScreenState> {
        return syncManager.state.flatMapLatest { featureState ->
            val screenStateFlow: Flow<ScreenState> = when (featureState) {
                SyncFeatureState.Loading -> flow { emit(ScreenState.Loading) }
                SyncFeatureState.Disabled,
                is SyncFeatureState.Error -> {
                    driveOAuthClient.connectionError.map { error ->
                        ScreenState.Guide(connectionError = error)
                    }
                }

                is SyncFeatureState.Enabled -> flow {

                    coroutineScope {

                        val localSyncDataInfoFlow = merge(
                            appPreferences.localDataId.onModified,
                            appPreferences.localDataTimestamp.onModified
                        )
                            .map { Unit }
                            .onStart { emit(Unit) }
                            .map { getLocalSyncDataInfoUseCase() }
                            .stateIn(this)

                        val screenState = ScreenState.SyncEnabled(
                            syncState = featureState.state,
                            localDataState = localSyncDataInfoFlow
                        )

                        emit(screenState)

                    }

                }

            }
            screenStateFlow
        }
    }

}