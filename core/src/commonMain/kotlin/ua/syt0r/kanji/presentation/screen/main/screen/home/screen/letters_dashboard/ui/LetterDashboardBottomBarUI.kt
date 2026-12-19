package ua.syt0r.kanji.presentation.screen.main.screen.home.screen.letters_dashboard.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardBottomBar
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardListMode
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardMergeBottomBar
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardSortBottomBar
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DecksSortRequestData
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.letters_dashboard.LettersDashboardScreenContract.ScreenState


@Composable
fun LetterDashboardBottomBarUI(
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
    ) {

        when (it) {
            is ScreenState.Loaded -> {

                val listState = it.listState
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
                        items = it.practiceTypeItems,
                        selectedItem = it.selectedPracticeTypeItem,
                        onFabClick = navigateToDeckPicker
                    )
                }

            }

            ScreenState.Loading -> Box(Modifier.fillMaxWidth())
        }

    }
}