package io.github.arseniishub.kanjidojo.presentation.preview.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.HomeScreenTab
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.HomeScreenUI
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.SyncIconIndicator
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.SyncIconState

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview(
    content: @Composable () -> Unit = { }
) {
    AppTheme {
        HomeScreenUI(
            availableTabs = HomeScreenTab.entries,
            syncIconState = rememberUpdatedState(
                SyncIconState(
                    loading = true,
                    indicator = SyncIconIndicator.Disabled
                )
            ),
            selectedTabState = HomeScreenTab.entries.first().run { rememberUpdatedState(this) },
            onTabSelected = {},
            onSyncButtonClick = {},
            screenTabContent = { content() }
        )
    }
}

@Preview(showSystemUi = true, device = Devices.PIXEL_C)
@Composable
private fun TabletPreview() {
    HomeScreenPreview()
}