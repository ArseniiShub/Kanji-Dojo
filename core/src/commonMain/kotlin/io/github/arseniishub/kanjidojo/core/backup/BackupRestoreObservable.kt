package io.github.arseniishub.kanjidojo.core.backup

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

class BackupRestoreObservable :
    BackupRestoreCompletionNotifier,
    BackupRestoreEventsProvider {

    private val _onRestoreEventsFlow = MutableSharedFlow<Unit>()
    override val onRestoreEventsFlow: SharedFlow<Unit> = _onRestoreEventsFlow

    override suspend fun notify() {
        _onRestoreEventsFlow.emit(Unit)
    }
}
