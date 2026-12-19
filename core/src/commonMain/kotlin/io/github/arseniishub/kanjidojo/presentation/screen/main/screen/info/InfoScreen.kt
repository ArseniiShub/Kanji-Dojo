package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info

import androidx.compose.runtime.Composable
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState

@Composable
fun InfoScreen(
    screenData: InfoScreenData,
    mainNavigationState: MainNavigationState,
    viewModel: InfoScreenContract.ViewModel = getMultiplatformViewModel(screenData),
) {
    InfoScreenUI(
        state = viewModel.state,
        onUpButtonClick = { mainNavigationState.navigateBack() },
        onLetterClick = {
            val nextScreenData = InfoScreenData.Letter(it)
            if (screenData != nextScreenData) {
                mainNavigationState.navigate(MainDestination.Info(nextScreenData))
            }
        },
        onWordClick = {
            val nextScreenData = it.toInfoScreenData()
            if (screenData != nextScreenData) {
                mainNavigationState.navigate(MainDestination.Info(nextScreenData))
            }
        },
        onDeckEntryMakeDue = { viewModel.makeDeckEntryDue(it) },
    )
}
