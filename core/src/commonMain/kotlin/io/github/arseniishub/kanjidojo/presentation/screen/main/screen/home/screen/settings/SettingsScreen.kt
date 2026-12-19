package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState

@Composable
fun SettingsScreen(
    mainNavigationState: MainNavigationState,
    viewModel: SettingsScreenContract.ViewModel = getMultiplatformViewModel(),
) {
    SettingsScreenUI(
        state = viewModel.state.collectAsState(),
        onBackupButtonClick = {
            mainNavigationState.navigate(MainDestination.Backup)
        },
        onSyncButtonClick = {
            mainNavigationState.navigate(MainDestination.Sync)
        },
        onAboutButtonClick = {
            mainNavigationState.navigate(MainDestination.About)
        },
        loadedContent = { screenState ->
            screenState.items.forEach { it.content(mainNavigationState) }
        },
    )
}
