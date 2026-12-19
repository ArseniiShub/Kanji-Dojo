package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState

@Composable
fun SyncScreen(
    mainNavigationState: MainNavigationState,
    viewModel: SyncScreenContract.ViewModel = getMultiplatformViewModel(),
) {
    SyncScreenUI(
        state = viewModel.state.collectAsState(),
        onUpClick = mainNavigationState::navigateBack,
        sync = viewModel::sync,
        refresh = viewModel::refresh,
        onConnectDrive = viewModel::connectDrive,
        onDisconnectDrive = viewModel::disconnect,
    )
}
