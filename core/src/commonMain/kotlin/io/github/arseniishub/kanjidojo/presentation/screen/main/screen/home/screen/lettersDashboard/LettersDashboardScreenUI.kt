package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import io.github.arseniishub.kanjidojo.presentation.common.ScreenLetterPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.rememberExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.theme.snapSizeTransform
import io.github.arseniishub.kanjidojo.presentation.common.ui.FancyLoading
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckActionsMenu
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardEmptyState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListMode
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardLoadedStateContainer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksMergeRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksSortRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.LetterDeckDashboardItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.MergeConfirmationDialog
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.addMergeItems
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.addSortItems
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.rememberDeckSortReorderableState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.LettersDashboardScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.ui.LetterDashboardBottomBarUI

@Composable
fun LettersDashboardScreenUI(
    state: State<ScreenState>,
    mergeDecks: (DecksMergeRequestData) -> Unit,
    sortDecks: (DecksSortRequestData) -> Unit,
    navigateToDeckDetails: (LetterDeckDashboardItem) -> Unit,
    navigateToDeckEdit: (LetterDeckDashboardItem) -> Unit,
    startQuickPractice: (LetterDeckDashboardItem, ScreenLetterPracticeType, List<String>) -> Unit,
    navigateToDeckPicker: () -> Unit,
) {
    Box {
        val extraListSpacerState = rememberExtraListSpacerState()

        var showMergeConfirmation by remember { mutableStateOf(false) }

        AnimatedContent(
            targetState = state.value,
            transitionSpec = { fadeIn() togetherWith fadeOut() using snapSizeTransform() },
        ) { screenState ->
            when (screenState) {
                ScreenState.Loading -> {
                    LoadingState()
                }

                is ScreenState.Loaded -> {
                    if (screenState.listState.items.isEmpty()) {
                        DeckDashboardEmptyState()
                    } else {
                        val practiceType = remember {
                            derivedStateOf { screenState.selectedPracticeTypeItem.value.practiceType }
                        }
                        val lazyListState = rememberLazyListState()
                        val reorderableState = rememberDeckSortReorderableState(
                            lazyListState = lazyListState,
                            listState = screenState.listState,
                        )
                        DeckDashboardLoadedStateContainer(extraListSpacerState, lazyListState) {
                            // sort and merge modes are entered from the long-press
                            // deck menu; their cancel/apply buttons live in the bottom bar
                            when (val currentMode = screenState.listState.mode.value) {
                                is DeckDashboardListMode.Browsing -> {
                                    screenState.listState.addBrowseItems(
                                        scope = this,
                                        practiceType = practiceType,
                                        showPendingNewIndicator = screenState.listState.showDailyNewIndicator,
                                        navigateToDetails = navigateToDeckDetails,
                                        navigateToEdit = navigateToDeckEdit,
                                        navigateToPractice = startQuickPractice,
                                        onSortDeck = {
                                            screenState.listState.mode.value = DeckDashboardListMode.SortMode(
                                                reorderedList = mutableStateOf(screenState.listState.items),
                                            )
                                        },
                                        onMergeDeck = {
                                            screenState.listState.mode.value = DeckDashboardListMode.MergeMode(
                                                selected = mutableStateOf(emptySet()),
                                                title = mutableStateOf(""),
                                            )
                                        },
                                    )
                                }

                                is DeckDashboardListMode.MergeMode -> {
                                    screenState.listState.addMergeItems(
                                        scope = this,
                                        listMode = currentMode,
                                    )
                                }

                                is DeckDashboardListMode.SortMode -> {
                                    screenState.listState.addSortItems(
                                        scope = this,
                                        listMode = currentMode,
                                        reorderableState = reorderableState,
                                        showNewIndicator = screenState.listState.showDailyNewIndicator,
                                        studyProgressOf = { it.studyProgress.getValue(practiceType.value) },
                                        // no header item in browsing mode, so the decks stay in place
                                        showSortTitle = false,
                                    )
                                }
                            }
                        }

                        val mergeMode = screenState.listState.mode.value as? DeckDashboardListMode.MergeMode
                        if (mergeMode != null && showMergeConfirmation) {
                            MergeConfirmationDialog(
                                decks = screenState.listState.items,
                                listMode = mergeMode,
                                onDismissRequest = { showMergeConfirmation = false },
                                onConfirmed = { data ->
                                    showMergeConfirmation = false
                                    screenState.listState.mode.value = DeckDashboardListMode.Browsing
                                    mergeDecks(data)
                                },
                            )
                        }
                    }
                }
            }
        }

        LetterDashboardBottomBarUI(
            state = state,
            navigateToDeckPicker = navigateToDeckPicker,
            sortDecks = sortDecks,
            onMergeApply = { showMergeConfirmation = true },
            modifier = Modifier.align(Alignment.BottomCenter)
                .onGloballyPositioned { extraListSpacerState.updateOverlay(it) },
        )
    }
}

@Composable
private fun LoadingState() {
    FancyLoading(Modifier.fillMaxSize().wrapContentSize())
}

private fun DeckDashboardListState.addBrowseItems(
    scope: LazyListScope,
    practiceType: State<ScreenLetterPracticeType>,
    showPendingNewIndicator: Boolean,
    navigateToDetails: (LetterDeckDashboardItem) -> Unit,
    navigateToEdit: (LetterDeckDashboardItem) -> Unit,
    navigateToPractice: (LetterDeckDashboardItem, ScreenLetterPracticeType, List<String>) -> Unit,
    onSortDeck: () -> Unit,
    onMergeDeck: () -> Unit,
) = scope.apply {
    val canSort = items.size > 1

    items(
        items = items,
        key = { DeckDashboardListMode.Browsing::class.simpleName to it.deckId },
    ) { item ->

        item as LetterDeckDashboardItem

        val studyProgress = remember {
            derivedStateOf { item.studyProgress.getValue(practiceType.value) }
        }

        // long-press opens the deck actions menu (sort / merge) instead of
        // entering a mode directly
        var showDeckActionsMenu by remember(item.deckId) { mutableStateOf(false) }

        DeckDashboardListItem(
            itemKey = item.deckId,
            title = item.title,
            elapsedSinceLastReview = item.elapsedSinceLastReview,
            showNewIndicator = showPendingNewIndicator,
            studyProgress = studyProgress.value,
            onDetailsClick = { navigateToDetails(item) },
            onEditClick = { navigateToEdit(item) },
            navigateToPractice = { navigateToPractice(item, practiceType.value, it) },
            onLongClick = if (canSort) {
                { showDeckActionsMenu = true }
            } else {
                null
            },
            rowMenuContent = if (showDeckActionsMenu) {
                {
                    DeckActionsMenu(
                        onDismiss = { showDeckActionsMenu = false },
                        onSortClick = {
                            showDeckActionsMenu = false
                            onSortDeck()
                        },
                        onMergeClick = {
                            showDeckActionsMenu = false
                            onMergeDeck()
                        },
                    )
                }
            } else {
                null
            },
        )
    }
}
