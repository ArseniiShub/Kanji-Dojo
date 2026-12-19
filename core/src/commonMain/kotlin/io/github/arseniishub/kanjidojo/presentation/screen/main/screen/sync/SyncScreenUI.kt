package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.format
import io.github.arseniishub.kanjidojo.core.sync.SyncState
import io.github.arseniishub.kanjidojo.core.toLocalDateTime
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesSyncDataInfo
import io.github.arseniishub.kanjidojo.presentation.common.CommonDateTimeFormat
import io.github.arseniishub.kanjidojo.presentation.common.InvertedButton
import io.github.arseniishub.kanjidojo.presentation.common.ScrollableScreenContainer
import io.github.arseniishub.kanjidojo.presentation.common.clickable
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.ExtraIcons
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloud
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloudCanceled
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloudCheck
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloudChecking
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloudConflict
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloudDownload
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloudError
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloudOff
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.SyncCloudUpload
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.theme.errorColors
import io.github.arseniishub.kanjidojo.presentation.common.theme.extraColorScheme
import io.github.arseniishub.kanjidojo.presentation.common.theme.snapToBiggerContainerCrossfadeTransitionSpec
import io.github.arseniishub.kanjidojo.presentation.common.ui.FancyLoading
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync.SyncScreenContract.ScreenState
import kotlinx.datetime.format
import kotlin.time.Instant

@Composable
fun SyncScreenUI(
    state: State<ScreenState>,
    onUpClick: () -> Unit,
    sync: () -> Unit,
    refresh: () -> Unit,
    onConnectDrive: () -> Unit,
    onDisconnectDrive: () -> Unit,
) {
    val strings = resolveString { this.sync }

    ScreenContainer(
        state = state,
        onUpClick = onUpClick,
        loading = { FancyLoading(Modifier.fillMaxSize().wrapContentSize()) },
        guide = { screenState ->

            ScrollableScreenContainer {
                Text(
                    text = strings.guideMessage,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp),
                )

                Text(
                    text = strings.guidePrivacyMessage,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp),
                )

                if (screenState.connectionError != null) {
                    ConnectionErrorListItem(
                        title = strings.connectionErrorTitle,
                        message = screenState.connectionError,
                    )
                    Spacer(Modifier.height(16.dp))
                }

                InvertedButton(
                    onClick = onConnectDrive,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.connectButton)
                }
            }
        },
        syncEnabled = { screenState ->
            ScrollableScreenContainer {
                val syncState = screenState.syncState.collectAsState().value
                SyncStatusListItem(
                    syncState = syncState,
                    onRefresh = refresh,
                )

                if (syncState is SyncState.Error.Api) {
                    SyncErrorListItem(
                        issue = syncState.issue,
                        onConnectDrive = onConnectDrive,
                    )
                }

                ConnectedListItem(
                    onDisconnect = onDisconnectDrive,
                )

                LocalSyncDataListItem(
                    localData = screenState.localDataState.collectAsState().value,
                )

                Spacer(Modifier.weight(1f))

                InvertedButton(
                    onClick = sync,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.syncButton)
                    Icon(Icons.Default.Sync, null)
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScreenContainer(
    state: State<ScreenState>,
    onUpClick: () -> Unit,
    loading: @Composable () -> Unit,
    guide: @Composable (screenState: ScreenState.Guide) -> Unit,
    syncEnabled: @Composable (screenState: ScreenState.SyncEnabled) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(resolveString { sync.title }) },
                navigationIcon = {
                    IconButton(onUpClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
            )
        },
    ) { paddingValues ->

        AnimatedContent(
            targetState = state.value,
            modifier = Modifier.padding(paddingValues).padding(horizontal = 20.dp),
            transitionSpec = snapToBiggerContainerCrossfadeTransitionSpec(),
        ) { screenState ->

            when (screenState) {
                ScreenState.Loading -> loading()
                is ScreenState.Guide -> guide(screenState)
                is ScreenState.SyncEnabled -> syncEnabled(screenState)
            }
        }
    }
}

@Composable
private fun ConnectionErrorListItem(title: String, message: String) {
    ListItem(
        leadingContent = { Icon(Icons.Default.Error, null) },
        content = { Text(title) },
        supportingContent = { Text(message) },
        colors = ListItemDefaults.errorColors(),
        modifier = Modifier.clip(MaterialTheme.shapes.medium),
    )
}

@Composable
private fun ConnectedListItem(onDisconnect: () -> Unit) {
    val strings = resolveString { sync }

    ListItem(
        modifier = Modifier.clip(MaterialTheme.shapes.medium),
        leadingContent = {
            Icon(
                ExtraIcons.SyncCloud,
                null,
                tint = MaterialTheme.extraColorScheme.success,
                modifier = Modifier.size(32.dp),
            )
        },
        content = { Text(strings.connectedTitle) },
        trailingContent = {
            IconButton(onClick = onDisconnect) {
                Icon(
                    ExtraIcons.SyncCloudOff,
                    strings.disconnectButton,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
    )
}

@Composable
private fun SyncStatusListItem(syncState: SyncState, onRefresh: () -> Unit) {
    val strings = resolveString { sync }
    val statusMessage: String
    val statusIcon: ImageVector
    val statusTint: Color

    when (syncState) {
        SyncState.Refreshing -> {
            statusMessage = strings.statusMessageLoading
            statusIcon = ExtraIcons.SyncCloudChecking
            statusTint = MaterialTheme.extraColorScheme.new
        }

        is SyncState.Conflict -> {
            statusMessage = strings.statusMessageDataDiffer
            statusIcon = ExtraIcons.SyncCloudConflict
            statusTint = MaterialTheme.extraColorScheme.due
        }

        is SyncState.TrackingChanges -> {
            val uploadAvailable = syncState.uploadAvailable.collectAsState().value
            if (uploadAvailable) {
                statusMessage = strings.statusMessageLocalNewer
                statusIcon = ExtraIcons.SyncCloudUpload
                statusTint = MaterialTheme.extraColorScheme.due
            } else {
                statusMessage = strings.statusMessageUpToDate
                statusIcon = ExtraIcons.SyncCloudCheck
                statusTint = MaterialTheme.extraColorScheme.success
            }
        }

        is SyncState.Error.Api -> {
            statusMessage = strings.statusMessageError
            statusIcon = ExtraIcons.SyncCloudError
            statusTint = MaterialTheme.colorScheme.primary
        }

        SyncState.Uploading -> {
            statusMessage = strings.statusMessageUploading
            statusIcon = ExtraIcons.SyncCloudUpload
            statusTint = MaterialTheme.extraColorScheme.new
        }

        SyncState.Downloading -> {
            statusMessage = strings.statusMessageDownloading
            statusIcon = ExtraIcons.SyncCloudDownload
            statusTint = MaterialTheme.extraColorScheme.new
        }

        SyncState.Canceled -> {
            statusMessage = strings.statusMessageCanceled
            statusIcon = ExtraIcons.SyncCloudCanceled
            statusTint = MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    ListItem(
        leadingContent = { Icon(statusIcon, null, tint = statusTint, modifier = Modifier.size(32.dp)) },
        content = { Text(strings.statusTitle) },
        supportingContent = { Text(statusMessage) },
        trailingContent = {
            IconButton(
                onClick = onRefresh,
                enabled = when (syncState) {
                    SyncState.Refreshing,
                    SyncState.Uploading,
                    SyncState.Downloading,
                    -> false

                    else -> true
                },
            ) {
                Icon(Icons.Default.Refresh, strings.statusRefreshButton)
            }
        },
    )
}

@Composable
private fun SyncErrorListItem(issue: ApiRequestIssue, onConnectDrive: () -> Unit) {
    val strings = resolveString { sync }

    val title: String
    val message: String
    val trailingIcon: ImageVector?
    val onClick: (() -> Unit)?

    when (issue) {
        ApiRequestIssue.NoConnection -> {
            title = strings.errorNoConnectionTitle
            message = strings.errorNoConnectionMessage
            trailingIcon = null
            onClick = null
        }

        ApiRequestIssue.NotAuthenticated -> {
            title = strings.errorSessionExpiredTitle
            message = strings.errorSessionExpiredMessage
            trailingIcon = Icons.AutoMirrored.Default.KeyboardArrowRight
            onClick = onConnectDrive
        }

        is ApiRequestIssue.Other -> {
            title = strings.errorOtherTitle
            message = issue.throwable.message
                ?: strings.errorOtherMessageFallback
            trailingIcon = null
            onClick = null
        }
    }

    ListItem(
        leadingContent = { Icon(Icons.Default.Error, null) },
        content = { Text(title) },
        supportingContent = { Text(message) },
        trailingContent = trailingIcon?.let {
            { Icon(it, null) }
        },
        colors = ListItemDefaults.errorColors(),
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick),
    )
}

@Composable
private fun LocalSyncDataListItem(localData: PreferencesSyncDataInfo) {
    val strings = resolveString { sync }

    ListItem(
        modifier = Modifier.clip(MaterialTheme.shapes.medium),
        leadingContent = { Icon(Icons.Default.SdStorage, null, modifier = Modifier.size(32.dp)) },
        content = { Text(strings.localDataTitle) },
        supportingContent = {
            Column {
                Text(
                    text = strings.localDataIdTemplate.format(localData.dataId),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )

                val formattedTimestamp = localData.dataTimestamp
                    ?.let { Instant.fromEpochMilliseconds(it) }
                    ?.toLocalDateTime()
                    ?.format(CommonDateTimeFormat)
                    ?: "-"

                Text(
                    text = strings.localDataTimestampTemplate.format(formattedTimestamp),
                )
            }
        },
    )
}
