package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.core.appData.data.formattedVocabStringReading
import io.github.arseniishub.kanjidojo.presentation.common.MultiplatformDialog
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.clickable
import io.github.arseniishub.kanjidojo.presentation.common.rememberExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.theme.snapSizeTransform
import io.github.arseniishub.kanjidojo.presentation.common.ui.AppSearchField
import io.github.arseniishub.kanjidojo.presentation.common.ui.FancyLoading
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckActionsMenu
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardEmptyState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListMode
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardLoadedStateContainer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksMergeRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksSortRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.MergeConfirmationDialog
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.VocabDeckDashboardItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.addMergeItems
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.addSortItems
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.rememberDeckSortReorderableState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.VocabDashboardScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.VocabDashboardScreenContract.VocabDashboardSearchState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.ui.VocabDashboardBottomBarUI
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.VocabDeckSearchGroupData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.VocabDeckSearchWordData

private data class WordRemoveRequest(val deckId: Long, val word: VocabDeckSearchWordData)

@Composable
fun VocabDashboardScreenUI(
    screenState: State<ScreenState>,
    searchState: State<VocabDashboardSearchState>,
    mergeDecks: (DecksMergeRequestData) -> Unit,
    sortDecks: (DecksSortRequestData) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchWordClick: (VocabDeckSearchWordData) -> Unit,
    onSearchDeckClick: (Long) -> Unit,
    onSearchWordEditClick: (Long, VocabDeckSearchWordData) -> Unit,
    onSearchWordRemoveClick: (Long, VocabDeckSearchWordData) -> Unit,
    navigateToDeckDetails: (VocabDeckDashboardItem) -> Unit,
    navigateToDeckEdit: (VocabDeckDashboardItem) -> Unit,
    startQuickPractice: (VocabDeckDashboardItem, ScreenVocabPracticeType, List<Long>) -> Unit,
    createDeck: () -> Unit,
) {
    val extraListSpacerState = rememberExtraListSpacerState()

    var showMergeConfirmation by remember { mutableStateOf(false) }

    var wordRemoveRequest by remember { mutableStateOf<WordRemoveRequest?>(null) }
    if (wordRemoveRequest != null) {
        val request = wordRemoveRequest!!
        VocabSearchRemoveWordDialog(
            word = request.word,
            onDismissRequest = { wordRemoveRequest = null },
            onConfirm = {
                wordRemoveRequest = null
                onSearchWordRemoveClick(request.deckId, request.word)
            },
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        AnimatedContent(
            targetState = screenState.value,
            transitionSpec = { fadeIn() togetherWith fadeOut() using snapSizeTransform() },
            modifier = Modifier.fillMaxSize(),
        ) { screenState ->

            when (screenState) {
                ScreenState.Loading -> FancyLoading(Modifier.fillMaxSize().wrapContentSize())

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
                                    item(key = "search_field") {
                                        val softwareKeyboardController = LocalSoftwareKeyboardController.current
                                        AppSearchField(
                                            query = searchState.value.query,
                                            onQueryChange = onSearchQueryChange,
                                            hint = resolveString { deckEdit.vocabSearchHint },
                                            modifier = Modifier.padding(horizontal = 20.dp),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActionHandler {
                                                softwareKeyboardController?.hide()
                                            },
                                        )
                                    }

                                    val currentSearchState = searchState.value
                                    if (currentSearchState.query.trim().isEmpty()) {
                                        screenState.listState.addBrowseItems(
                                            scope = this,
                                            practiceType = practiceType,
                                            showNewIndicator = screenState.listState.showDailyNewIndicator,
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
                                    } else {
                                        addSearchItems(
                                            searchState = currentSearchState,
                                            onWordClick = onSearchWordClick,
                                            onDeckClick = onSearchDeckClick,
                                            onWordEditClick = onSearchWordEditClick,
                                            onWordRemoveClick = { deckId, word ->
                                                wordRemoveRequest = WordRemoveRequest(deckId, word)
                                            },
                                        )
                                    }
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
                                        showSortTitle = true,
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

        VocabDashboardBottomBarUI(
            state = screenState,
            navigateToDeckPicker = createDeck,
            sortDecks = sortDecks,
            onMergeApply = { showMergeConfirmation = true },
            modifier = Modifier.align(Alignment.BottomCenter)
                .onGloballyPositioned { extraListSpacerState.updateOverlay(it) },
        )
    }
}

private fun DeckDashboardListState.addBrowseItems(
    scope: LazyListScope,
    practiceType: State<ScreenVocabPracticeType>,
    showNewIndicator: Boolean,
    navigateToDetails: (VocabDeckDashboardItem) -> Unit,
    navigateToEdit: (VocabDeckDashboardItem) -> Unit,
    navigateToPractice: (VocabDeckDashboardItem, ScreenVocabPracticeType, List<Long>) -> Unit,
    onSortDeck: () -> Unit,
    onMergeDeck: () -> Unit,
) = scope.apply {
    val canSort = items.size > 1

    items(
        items = items,
        key = { DeckDashboardListMode.Browsing::class.simpleName to it.deckId },
    ) { item ->

        item as VocabDeckDashboardItem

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
            showNewIndicator = showNewIndicator,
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

private fun LazyListScope.addSearchItems(
    searchState: VocabDashboardSearchState,
    onWordClick: (VocabDeckSearchWordData) -> Unit,
    onDeckClick: (Long) -> Unit,
    onWordEditClick: (Long, VocabDeckSearchWordData) -> Unit,
    onWordRemoveClick: (Long, VocabDeckSearchWordData) -> Unit,
) {
    val groups = searchState.groups

    if (groups.isEmpty()) {
        item(key = "search_placeholder") {
            if (searchState.isLoading) {
                FancyLoading(
                    modifier = Modifier.fillMaxWidth().wrapContentSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = resolveString { vocabDashboard.searchNoResults },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    } else {
        groups.forEach { group ->
            item(key = "search_deck_${group.deckId}") {
                DeckSearchHeaderItem(
                    group = group,
                    onClick = { onDeckClick(group.deckId) },
                )
            }
            items(
                items = group.words,
                key = { "search_word_${it.cardId}" },
            ) { word ->
                WordSearchItem(
                    word = word,
                    onClick = { onWordClick(word) },
                    onEditClick = { onWordEditClick(group.deckId, word) },
                    onRemoveClick = { onWordRemoveClick(group.deckId, word) },
                )
            }
        }
    }
}

@Composable
private fun DeckSearchHeaderItem(group: VocabDeckSearchGroupData, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        Text(
            text = group.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WordSearchItem(
    word: VocabDeckSearchWordData,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit,
) {
    ListItem(
        content = {
            Text(
                text = formattedVocabStringReading(
                    kanaReading = word.kanaReading,
                    kanjiReading = word.kanjiReading,
                ),
            )
        },
        supportingContent = word.meaning?.let { meaning ->
            { Text(meaning) }
        },
        trailingContent = {
            // ListItem places the trailing content in a Box, so the
            // buttons must be arranged in a Row to stay on one line
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEditClick) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = resolveString { vocabDashboard.searchEditButton },
                    )
                }
                IconButton(onClick = onRemoveClick) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = resolveString { vocabDashboard.searchRemoveButton },
                    )
                }
            }
        },
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick),
    )
}

@Composable
private fun VocabSearchRemoveWordDialog(
    word: VocabDeckSearchWordData,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    MultiplatformDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(resolveString { vocabDashboard.searchRemoveTitle })
        },
        content = {
            Text(
                resolveString {
                    vocabDashboard.searchRemoveMessage(
                        formattedVocabStringReading(
                            kanaReading = word.kanaReading,
                            kanjiReading = word.kanjiReading,
                        ),
                    )
                },
            )
        },
        buttons = {
            TextButton(onDismissRequest) {
                Text(resolveString { vocabDashboard.searchRemoveCancel })
            }
            TextButton(onConfirm) {
                Text(resolveString { vocabDashboard.searchRemoveConfirm })
            }
        },
    )
}
