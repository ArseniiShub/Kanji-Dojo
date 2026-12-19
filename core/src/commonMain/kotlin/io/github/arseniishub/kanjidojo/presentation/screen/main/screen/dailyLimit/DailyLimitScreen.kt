package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.dailyLimit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState


@Composable
fun DailyLimitScreen(
    mainNavigationState: MainNavigationState,
    viewModel: DailyLimitScreenContract.ViewModel = getMultiplatformViewModel()
) {

    DailyLimitScreenUI(
        state = viewModel.state.collectAsState(),
        navigateBack = { mainNavigationState.navigateBack() },
        saveChanges = { viewModel.saveChanges() }
    )

}
