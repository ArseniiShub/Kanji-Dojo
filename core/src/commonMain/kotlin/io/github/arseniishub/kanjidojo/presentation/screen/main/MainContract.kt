package io.github.arseniishub.kanjidojo.presentation.screen.main

import io.github.arseniishub.kanjidojo.core.sync.SyncConflictResolveStrategy
import io.github.arseniishub.kanjidojo.core.userData.database.DatabaseMigrationState
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface MainContract {

    interface ViewModel {
        val notifications: SharedFlow<MainSnackbarNotification>
        val migrationState: StateFlow<DatabaseMigrationState>
        val syncDialogState: StateFlow<SyncDialogState>
        fun cancelSync()
        fun resolveSyncConflict(strategy: SyncConflictResolveStrategy)
        fun showSnackbar(message: String)
    }
}
