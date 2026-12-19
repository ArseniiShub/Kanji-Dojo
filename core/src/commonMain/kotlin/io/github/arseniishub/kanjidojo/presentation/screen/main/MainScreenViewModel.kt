package io.github.arseniishub.kanjidojo.presentation.screen.main

import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.emitWhenWithSubscribers
import io.github.arseniishub.kanjidojo.core.format
import io.github.arseniishub.kanjidojo.core.sync.SyncConflictResolveStrategy
import io.github.arseniishub.kanjidojo.core.sync.SyncDataDiffType
import io.github.arseniishub.kanjidojo.core.sync.SyncFeatureState
import io.github.arseniishub.kanjidojo.core.sync.SyncManager
import io.github.arseniishub.kanjidojo.core.sync.SyncState
import io.github.arseniishub.kanjidojo.core.userData.database.DatabaseMigrationState
import io.github.arseniishub.kanjidojo.core.userData.database.UserDataDatabaseContract
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.getStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModel(
    private val viewModelScope: CoroutineScope,
    migrationObservable: UserDataDatabaseContract.MigrationObservable,
    private val syncManager: SyncManager,
) : MainContract.ViewModel {

    private val _notifications = MutableSharedFlow<MainSnackbarNotification>()
    override val notifications: SharedFlow<MainSnackbarNotification> = _notifications

    override val migrationState: StateFlow<DatabaseMigrationState> = migrationObservable.state

    private val _syncDialogState = MutableStateFlow<SyncDialogState>(SyncDialogState.Hidden)
    override val syncDialogState: StateFlow<SyncDialogState> = _syncDialogState

    init {
        syncManager.state
            .flatMapLatest { syncDialogStateFlow(it) }
            .onEach { _syncDialogState.value = it }
            .launchIn(viewModelScope)
    }

    override fun cancelSync() {
        when (val syncState = syncManager.state.value) {
            SyncFeatureState.Disabled,
            SyncFeatureState.Loading,
            -> Unit

            is SyncFeatureState.Enabled -> syncState.cancel()

            is SyncFeatureState.Error -> _syncDialogState.value = SyncDialogState.Hidden
        }
    }

    override fun resolveSyncConflict(strategy: SyncConflictResolveStrategy) {
        when (val syncState = syncManager.state.value) {
            is SyncFeatureState.Enabled -> syncState.resolveConflict(strategy)
            else -> Unit
        }
    }

    private fun syncDialogStateFlow(syncFeatureState: SyncFeatureState) = channelFlow<SyncDialogState> {
        when (syncFeatureState) {
            SyncFeatureState.Disabled,
            SyncFeatureState.Loading,
            -> {
                send(SyncDialogState.Hidden)
            }

            is SyncFeatureState.Error -> {
                send(SyncDialogState.Error.Api(syncFeatureState.issue))
            }

            is SyncFeatureState.Enabled -> {
                syncFeatureState.state
                    .onEach { handleEnabledSyncState(it) }
                    .collect()
            }
        }
    }

    private suspend fun ProducerScope<SyncDialogState>.handleEnabledSyncState(syncState: SyncState) {
        val a = when (syncState) {
            SyncState.Refreshing,
            SyncState.Canceled,
            is SyncState.TrackingChanges,
            -> SyncDialogState.Hidden

            SyncState.Uploading -> SyncDialogState.Uploading

            SyncState.Downloading -> SyncDialogState.Downloading

            is SyncState.Conflict -> {
                when (syncState.diffType) {
                    SyncDataDiffType.RemoteUnsupported -> {
                        notifySyncError(SyncDialogState.Error.Unsupported)
                        SyncDialogState.Hidden
                    }

                    else -> SyncDialogState.Conflict(
                        diffType = syncState.diffType,
                        remoteDataTime = syncState.remoteDataInfo.dataTimestamp
                            ?.let { Instant.fromEpochMilliseconds(it) }
                            ?.toLocalDateTime(TimeZoneContext.System.currentTimeZone()),
                        lastSyncTime = syncState.cachedDataInfo?.dataTimestamp
                            ?.let { Instant.fromEpochMilliseconds(it) }
                            ?.toLocalDateTime(TimeZoneContext.System.currentTimeZone()),
                    )
                }
            }

            is SyncState.Error.Api -> {
                notifySyncError(SyncDialogState.Error.Api(syncState.issue))
                SyncDialogState.Hidden
            }
        }
        send(a)
    }

    override fun showSnackbar(message: String) {
        viewModelScope.launch {
            _notifications.emitWhenWithSubscribers(
                MainSnackbarNotification(
                    message = message,
                    isError = false,
                    handleAction = { null },
                ),
            )
        }
    }

    private fun notifySyncError(error: SyncDialogState.Error) {
        val strings = getStrings().syncSnackbar
        val issueDescription = when (error) {
            is SyncDialogState.Error.Api -> {
                when (error.issue) {
                    ApiRequestIssue.NoConnection -> strings.errorNoConnection
                    ApiRequestIssue.NotAuthenticated -> strings.errorNotAuthenticated
                    is ApiRequestIssue.Other -> null
                }
            }

            is SyncDialogState.Error.Unsupported -> strings.errorDataNotSupported
        }

        val snackbarMessage = when {
            issueDescription != null -> strings.errorMessageTemplate.format(issueDescription)
            else -> strings.errorMessageNoReason
        }

        val notification = MainSnackbarNotification(
            message = snackbarMessage,
            isError = true,
            actionLabel = strings.actionButton,
            handleAction = {
                _syncDialogState.value = error
                null
            },
        )

        viewModelScope.launch { _notifications.emitWhenWithSubscribers(notification) }
    }
}
