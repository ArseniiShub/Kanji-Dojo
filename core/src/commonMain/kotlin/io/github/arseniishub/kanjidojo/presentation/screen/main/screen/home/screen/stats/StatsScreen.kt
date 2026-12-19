package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel

@Composable
fun StatsScreen(
    viewModel: StatsScreenContract.ViewModel = getMultiplatformViewModel()
) {

    StatsScreenUI(state = viewModel.state.collectAsState())

}