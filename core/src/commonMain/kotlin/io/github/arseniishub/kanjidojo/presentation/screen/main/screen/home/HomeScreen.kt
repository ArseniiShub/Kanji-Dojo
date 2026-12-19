package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState

@Composable
fun HomeScreen(
    mainNavigationState: MainNavigationState,
    viewModel: HomeScreenContract.ViewModel = getMultiplatformViewModel(),
) {

    // Wait for the async default-tab load; the navigation state is created once.
    val defaultTab = viewModel.defaultTab.collectAsState().value
    if (defaultTab == null) return

    val homeNavigationState = rememberHomeNavigationState(defaultTab)

    val tabContent = remember {
        movableContentOf { HomeNavigationContent(homeNavigationState, mainNavigationState) }
    }

    HomeScreenUI(
        availableTabs = HomeScreenTab.VisibleTabs,
        selectedTabState = homeNavigationState.selectedTab,
        syncIconState = viewModel.syncIconState.collectAsState(),
        onTabSelected = { homeNavigationState.navigate(it) },
        onSyncButtonClick = {
            val isSyncStarted = viewModel.trySync()
            if (!isSyncStarted) mainNavigationState.navigate(MainDestination.Sync)
        }
    ) {

        tabContent()

    }

}