package io.github.arseniishub.kanjidojo.presentation.preview.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.sync.SyncDataDiffType
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.screen.main.SyncDialogState
import io.github.arseniishub.kanjidojo.presentation.screen.main.features.SyncDialog

@Preview
@Composable
private fun BasePreview(
    state: SyncDialogState = SyncDialogState.Uploading
) {
    AppTheme(false) {
        SyncDialog(
            state = rememberUpdatedState(state),
            cancelSync = { },
            resolveConflict = {}
        )
    }
}

@Preview
@Composable
private fun DownloadPreview() = BasePreview(
    state = SyncDialogState.Downloading
)

@Preview
@Composable
private fun ErrorPreview(
    issue: ApiRequestIssue = ApiRequestIssue.Other(Throwable("Sample error"))
) = BasePreview(
    state = SyncDialogState.Error.Api(
        issue = issue
    )
)

@Preview
@Composable
private fun NotAuthenticatedErrorPreview() = BasePreview(
    state = SyncDialogState.Error.Api(
        issue = ApiRequestIssue.NotAuthenticated
    )
)

@Preview
@Composable
private fun OtherErrorPreview() = BasePreview(
    state = SyncDialogState.Error.Api(
        issue = ApiRequestIssue.Other(Throwable("Other issue occured"))
    )
)


@Preview
@Composable
private fun ConflictRemotePreview() = BasePreview(
    state = SyncDialogState.Conflict(
        diffType = SyncDataDiffType.RemoteNewer,
        remoteDataTime = null,
        lastSyncTime = null
    )
)

@Preview
@Composable
private fun ConflictLocalPreview() = BasePreview(
    state = SyncDialogState.Conflict(
        diffType = SyncDataDiffType.Incompatible,
        remoteDataTime = null,
        lastSyncTime = null
    )
)

@Preview
@Composable
private fun RemoteUnsupportedPreview() = BasePreview(
    state = SyncDialogState.Error.Unsupported
)

