package io.github.arseniishub.kanjidojo.presentation.screen.main

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.compositionLocalOf
import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.sync.SyncDataDiffType
import kotlinx.datetime.LocalDateTime

// Lets nested screens push small notifications into the main screen snackbar.
val LocalShowSnackbar = compositionLocalOf<(String) -> Unit> { {} }

data class MainSnackbarNotification(
    override val message: String,
    val isError: Boolean,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = true,
    override val duration: SnackbarDuration = SnackbarDuration.Long,
    val handleAction: () -> MainDestination?,
) : SnackbarVisuals

sealed interface SyncDialogState {

    data object Hidden : SyncDialogState

    data object Uploading : SyncDialogState
    data object Downloading : SyncDialogState

    data class Conflict(
        val diffType: SyncDataDiffType,
        val remoteDataTime: LocalDateTime?,
        val lastSyncTime: LocalDateTime?,
    ) : SyncDialogState

    sealed interface Error : SyncDialogState {
        data object Unsupported : Error
        data class Api(val issue: ApiRequestIssue) : Error
    }
}
