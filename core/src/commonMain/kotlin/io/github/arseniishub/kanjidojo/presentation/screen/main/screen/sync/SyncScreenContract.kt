package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync

import io.github.arseniishub.kanjidojo.core.sync.SyncState
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesSyncDataInfo
import kotlinx.coroutines.flow.StateFlow

interface SyncScreenContract {

    interface ViewModel {
        val state: StateFlow<ScreenState>
        fun sync()
        fun refresh()
        fun connectDrive()
        fun disconnect()
    }

    sealed interface ScreenState {
        object Loading : ScreenState

        data class Guide(val connectionError: String?) : ScreenState

        data class SyncEnabled(
            val syncState: StateFlow<SyncState>,
            val localDataState: StateFlow<PreferencesSyncDataInfo>,
        ) : ScreenState
    }
}
