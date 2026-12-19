package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home

import kotlinx.coroutines.flow.StateFlow

interface HomeScreenContract {

    interface ViewModel {
        /** null until the persisted default tab is loaded from storage */
        val defaultTab: StateFlow<HomeScreenTab?>
        val syncIconState: StateFlow<SyncIconState>
        fun trySync(): Boolean
    }

}