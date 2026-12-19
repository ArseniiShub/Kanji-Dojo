package io.github.arseniishub.kanjidojo.presentation.screen.main.features

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.sync.SyncConflictResolveStrategy
import io.github.arseniishub.kanjidojo.core.sync.SyncDataDiffType
import io.github.arseniishub.kanjidojo.presentation.common.MultiplatformDialog
import io.github.arseniishub.kanjidojo.presentation.common.clickable
import io.github.arseniishub.kanjidojo.presentation.common.copyCentered
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.SyncDialogStrings
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.theme.Dimens
import io.github.arseniishub.kanjidojo.presentation.screen.main.SyncDialogState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyncDialog(
    state: State<SyncDialogState>,
    cancelSync: () -> Unit,
    resolveConflict: (SyncConflictResolveStrategy) -> Unit,
) {
    val strings = resolveString { syncDialog }
    val currentState = state.value
    if (currentState is SyncDialogState.Hidden) return

    MultiplatformDialog(
        onDismissRequest = {},
        title = { Text(strings.title) },
        content = {
            Column(
                modifier = Modifier,
            ) {
                when (currentState) {
                    SyncDialogState.Uploading -> {
                        LoadingLayout(Icons.Outlined.CloudUpload, strings.uploadingMessage)
                        Spacer(Modifier.height(Dimens.ContentPaddingSmall))
                        CancelDialogButton(strings, cancelSync)
                    }

                    SyncDialogState.Downloading -> {
                        LoadingLayout(Icons.Outlined.CloudDownload, strings.downloadingMessage)
                        Spacer(Modifier.height(Dimens.ContentPaddingSmall))
                        CancelDialogButton(strings, cancelSync)
                    }

                    is SyncDialogState.Conflict -> {
                        ConflictContent(currentState.diffType, strings, resolveConflict, cancelSync)
                    }

                    is SyncDialogState.Error.Api -> {
                        ApiErrorContent(currentState.issue, strings, cancelSync)
                    }

                    is SyncDialogState.Error.Unsupported -> {
                        UnsupportedContent(strings, resolveConflict, cancelSync)
                    }
                }
            }
        },
        buttons = { },
    )
}

@Composable
private fun CancelDialogButton(strings: SyncDialogStrings, cancelSync: () -> Unit) {
    DialogButton(
        onClick = cancelSync,
        imageVector = Icons.Outlined.Close,
        label = strings.buttonCancel,
    )
}

@Composable
private fun ConflictContent(
    diffType: SyncDataDiffType,
    strings: SyncDialogStrings,
    resolveConflict: (SyncConflictResolveStrategy) -> Unit,
    cancelSync: () -> Unit,
) {
    val title: String
    val message: String

    when (diffType) {
        SyncDataDiffType.RemoteNewer -> {
            title = strings.conflictRemoteNewerTitle
            message = strings.conflictRemoteNewerMessage
        }

        SyncDataDiffType.Incompatible -> {
            title = strings.conflictIncompatibleTitle
            message = strings.conflictIncompatibleMessage
        }

        else -> error("Unexpected diffType[$diffType] for conflict state")
    }

    MessageLayout(title = title, message = message, imageVector = Icons.Outlined.CloudSync)
    Spacer(Modifier.height(Dimens.ContentPaddingSmall))

    if (diffType == SyncDataDiffType.Incompatible) {
        DialogButton(
            onClick = { resolveConflict(SyncConflictResolveStrategy.UploadLocal) },
            imageVector = Icons.Outlined.CloudUpload,
            label = strings.buttonUpload,
        )
    }

    if (diffType != SyncDataDiffType.Incompatible) {
        DialogButton(
            onClick = { resolveConflict(SyncConflictResolveStrategy.DownloadRemote) },
            imageVector = Icons.Outlined.CloudDownload,
            label = strings.buttonDownload,
        )
    }

    CancelDialogButton(strings, cancelSync)
}

@Composable
private fun ApiErrorContent(issue: ApiRequestIssue, strings: SyncDialogStrings, cancelSync: () -> Unit) {
    val title: String
    val message: String

    when (issue) {
        ApiRequestIssue.NoConnection,
        ApiRequestIssue.NotAuthenticated,
        -> {
            title = strings.errorNoNetworkTitle
            message = strings.errorNoNetworkMessage
        }

        is ApiRequestIssue.Other -> {
            title = strings.errorUnexpectedErrorTitle
            message = issue.throwable.message ?: strings.errorUnexpectedErrorMessage
        }
    }

    MessageLayout(title = title, message = message, imageVector = Icons.Outlined.SyncProblem)
    Spacer(Modifier.height(Dimens.ContentPaddingSmall))
    CancelDialogButton(strings, cancelSync)
}

@Composable
private fun UnsupportedContent(
    strings: SyncDialogStrings,
    resolveConflict: (SyncConflictResolveStrategy) -> Unit,
    cancelSync: () -> Unit,
) {
    MessageLayout(title = strings.errorUnsupportedDataTitle, message = strings.errorUnsupportedDataMessage)
    Spacer(Modifier.height(Dimens.ContentPaddingSmall))
    DialogButton(
        onClick = { resolveConflict(SyncConflictResolveStrategy.UploadLocal) },
        imageVector = Icons.Outlined.CloudUpload,
        label = strings.buttonUpload,
    )
    CancelDialogButton(strings, cancelSync)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DialogButton(onClick: () -> Unit, imageVector: ImageVector, label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick)
            .padding(horizontal = Dimens.SpacingBig, vertical = Dimens.SpacingBig),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMid),
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
        )
        Text(
            text = label,
            modifier = Modifier,
            style = MaterialTheme.typography.labelLarge.copyCentered(),
        )
    }
}

@Composable
private fun LoadingLayout(imageVector: ImageVector, message: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMid),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.SpacingBig),
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            modifier = Modifier.size(60.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        androidx.compose.material.LinearProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
        )
        Text(message)
    }
}

@Composable
private fun MessageLayout(title: String, message: String, imageVector: ImageVector = Icons.Outlined.CloudSync) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.SpacingBig),
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            modifier = Modifier
                .padding(bottom = Dimens.ContentPaddingSmall)
                .size(60.dp),
        )

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = Dimens.SpacingSmall),
        )

        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
