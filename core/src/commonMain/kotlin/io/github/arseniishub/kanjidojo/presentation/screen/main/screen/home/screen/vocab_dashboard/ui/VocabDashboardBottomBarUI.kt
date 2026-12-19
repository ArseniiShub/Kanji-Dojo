package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardBottomBar
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardListMode
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardMergeBottomBar
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardSortBottomBar
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.DecksSortRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.VocabDashboardScreenContract.ScreenState


@Composable
fun VocabDashboardBottomBarUI(
    state: State<ScreenState>,
    navigateToDeckPicker: () -> Unit,
    sortDecks: (DecksSortRequestData) -> Unit,
    onMergeApply: () -> Unit,
    modifier: Modifier
) {

    AnimatedContent(
        targetState = state.value,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier.fillMaxWidth()
    ) { screenState ->

        when (screenState) {
            is ScreenState.Loaded -> {

                val listState = screenState.listState
                val currentMode = listState.mode.value

                if (currentMode is DeckDashboardListMode.SortMode) {
                    DeckDashboardSortBottomBar(
                        onCancel = { listState.mode.value = DeckDashboardListMode.Browsing },
                        onApply = {
                            sortDecks(
                                DecksSortRequestData(
                                    reorderedList = currentMode.reorderedList.value,
                                    sortByTime = listState.sortByReviewTime
                                )
                            )
                        }
                    )
                } else if (currentMode is DeckDashboardListMode.MergeMode) {
                    DeckDashboardMergeBottomBar(
                        onCancel = { listState.mode.value = DeckDashboardListMode.Browsing },
                        onApply = onMergeApply,
                        applyEnabled = currentMode.selected.value.size >= 2 &&
                            currentMode.title.value.isNotBlank()
                    )
                } else {
                    DeckDashboardBottomBar(
                        items = screenState.practiceTypeItems,
                        selectedItem = screenState.selectedPracticeTypeItem,
                        onFabClick = navigateToDeckPicker
                    )
                }

            }

            ScreenState.Loading -> Box(Modifier.fillMaxWidth())
        }

    }
}