package io.github.arseniishub.kanjidojo.core.sync

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveOAuthClient
import io.github.arseniishub.kanjidojo.core.sync.use_case.HandleSyncIntentUseCase

interface SyncManager {
    val state: StateFlow<SyncFeatureState>
}

class DefaultSyncManager(
    private val driveOAuthClient: DriveOAuthClient,
    private val handleSyncIntentUseCase: HandleSyncIntentUseCase,
    dispatcher: CoroutineDispatcher = Dispatchers.IO
) : SyncManager {

    private val workerScope = CoroutineScope(dispatcher)

    private val _state = MutableStateFlow<SyncFeatureState>(SyncFeatureState.Loading)
    override val state: StateFlow<SyncFeatureState> = _state

    init {
        workerScope.launch { handleStateUpdates() }
    }

    private suspend fun handleStateUpdates() {
        syncFeatureStateFlow().collectLatest { syncFeatureState ->
            Logger.d("syncFeatureState[$syncFeatureState]")
            _state.value = syncFeatureState
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun syncFeatureStateFlow(): Flow<SyncFeatureState> {
        return driveOAuthClient.connected.transformLatest { connected ->
            when (connected) {
                false -> emit(SyncFeatureState.Disabled)

                true -> coroutineScope {
                    val enabledState = SyncEnabledState(
                        coroutineScope = this,
                        handleSyncIntentUseCase = handleSyncIntentUseCase,
                        driveOAuthClient = driveOAuthClient
                    )
                    emit(enabledState)
                }
            }
        }
    }


}

private class SyncEnabledState(
    private val coroutineScope: CoroutineScope,
    private val handleSyncIntentUseCase: HandleSyncIntentUseCase,
    private val driveOAuthClient: DriveOAuthClient
) : SyncFeatureState.Enabled {

    private data class IntentData(
        val intent: SyncIntent,
        val result: CompletableDeferred<SyncState>? = null
    )

    private val intentJobChannel = Channel<IntentData>(
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val _state = MutableStateFlow<SyncState>(SyncState.Refreshing)
    override val state: StateFlow<SyncState> = _state

    init {
        coroutineScope.launch {
            intentJobChannel.consumeAsFlow().collectLatest {
                val last = handleSyncIntentUseCase(coroutineScope, it.intent)
                    .onEach { syncState ->
                        syncState.updateAppState()
                        _state.value = syncState
                    }
                    .last()

                it.result?.complete(last)
            }
        }
        coroutineScope.launch { intentJobChannel.send(IntentData(SyncIntent.Refresh)) }
    }

    override fun sync(): CompletableDeferred<SyncState> {
        return handleIntent(SyncIntent.Sync)
    }

    override fun refresh() {
        handleIntent(SyncIntent.Refresh)
    }

    override fun resolveConflict(strategy: SyncConflictResolveStrategy) {
        handleIntent(SyncIntent.ResolveConflict(strategy))
    }

    override fun cancel() {
        handleIntent(SyncIntent.Cancel)
    }

    private fun handleIntent(intent: SyncIntent): CompletableDeferred<SyncState> {
        val completableDeferred = CompletableDeferred<SyncState>()
        coroutineScope.launch { intentJobChannel.send(IntentData(intent, completableDeferred)) }
        return completableDeferred
    }

    private suspend fun SyncState.updateAppState() {
        when (this) {
            is SyncState.Error.Api -> {
                if (issue == ApiRequestIssue.NotAuthenticated) {
                    driveOAuthClient.disconnect()
                }
            }

            else -> Unit
        }
    }

}