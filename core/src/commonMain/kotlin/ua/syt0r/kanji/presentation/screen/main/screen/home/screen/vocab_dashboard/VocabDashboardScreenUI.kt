package ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collect
import ua.syt0r.kanji.core.app_data.data.formattedVocabStringReading
import ua.syt0r.kanji.presentation.common.MultiplatformDialog
import ua.syt0r.kanji.presentation.common.ScreenVocabPracticeType
import ua.syt0r.kanji.presentation.common.clickable
import ua.syt0r.kanji.presentation.common.rememberExtraListSpacerState
import ua.syt0r.kanji.presentation.common.resources.string.resolveString
import ua.syt0r.kanji.presentation.common.theme.snapSizeTransform
import ua.syt0r.kanji.presentation.common.ui.FancyLoading
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardEmptyState
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardListItem
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardListMode
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardListState
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardLoadedStateContainer
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DecksMergeRequestData
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DecksSortRequestData
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.VocabDeckDashboardItem
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.addMergeItems
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.addSortItems
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.deckDashboardListModeButtons
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard.VocabDashboardScreenContract.ScreenState
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard.VocabDashboardScreenContract.VocabDashboardSearchState
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard.ui.VocabDashboardBottomBarUI
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.VocabDeckSearchGroupData
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.VocabDeckSearchWordData


private data class WordRemoveRequest(
    val deckId: Long,
    val word: VocabDeckSearchWordData
)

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
    createDeck: () -> Unit
) {

    val extraListSpacerState = rememberExtraListSpacerState()

    var wordRemoveRequest by remember { mutableStateOf<WordRemoveRequest?>(null) }
    if (wordRemoveRequest != null) {
        val request = wordRemoveRequest!!
        VocabSearchRemoveWordDialog(
            word = request.word,
            onDismissRequest = { wordRemoveRequest = null },
            onConfirm = {
                wordRemoveRequest = null
                onSearchWordRemoveClick(request.deckId, request.word)
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        AnimatedContent(
            targetState = screenState.value,
            transitionSpec = { fadeIn() togetherWith fadeOut() using snapSizeTransform() },
            modifier = Modifier.fillMaxSize()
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
                        DeckDashboardLoadedStateContainer(extraListSpacerState) {

                            if (screenState.listState.items.size > 1) {
                                deckDashboardListModeButtons(
                                    listState = screenState.listState,
                                    mergeDecks = mergeDecks,
                                    sortDecks = sortDecks,
                                    // merge and sort operate on the whole deck list, so they are
                                    // disabled while a search query filters the deck contents
                                    mergeSortEnabled = searchState.value.query.trim().isEmpty()
                                )
                            }

                            when (val currentMode = screenState.listState.mode.value) {
                                is DeckDashboardListMode.Browsing -> {

                                    item(key = "search_field") {
                                        VocabDashboardSearchField(
                                            query = searchState.value.query,
                                            onQueryChange = onSearchQueryChange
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
                                            navigateToPractice = startQuickPractice
                                        )
                                    } else {
                                        addSearchItems(
                                            searchState = currentSearchState,
                                            onWordClick = onSearchWordClick,
                                            onDeckClick = onSearchDeckClick,
                                            onWordEditClick = onSearchWordEditClick,
                                            onWordRemoveClick = { deckId, word ->
                                                wordRemoveRequest = WordRemoveRequest(deckId, word)
                                            }
                                        )
                                    }
                                }

                                is DeckDashboardListMode.MergeMode -> {
                                    screenState.listState.addMergeItems(
                                        scope = this,
                                        listMode = currentMode
                                    )
                                }

                                is DeckDashboardListMode.SortMode -> {
                                    screenState.listState.addSortItems(
                                        scope = this,
                                        listMode = currentMode
                                    )
                                }
                            }
                        }
                    }
                }
            }

        }

        VocabDashboardBottomBarUI(
            state = screenState,
            navigateToDeckPicker = createDeck,
            modifier = Modifier.align(Alignment.BottomCenter)
                .onGloballyPositioned { extraListSpacerState.updateOverlay(it) }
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
) = scope.apply {

    items(
        items = items,
        key = { DeckDashboardListMode.Browsing::class.simpleName to it.deckId }
    ) { item ->

        item as VocabDeckDashboardItem

        val studyProgress = remember {
            derivedStateOf { item.studyProgress.getValue(practiceType.value) }
        }

        DeckDashboardListItem(
            itemKey = item.deckId,
            title = item.title,
            elapsedSinceLastReview = item.elapsedSinceLastReview,
            showNewIndicator = showNewIndicator,
            studyProgress = studyProgress.value,
            onDetailsClick = { navigateToDetails(item) },
            onEditClick = { navigateToEdit(item) },
            navigateToPractice = { navigateToPractice(item, practiceType.value, it) }
        )

    }

}

private fun LazyListScope.addSearchItems(
    searchState: VocabDashboardSearchState,
    onWordClick: (VocabDeckSearchWordData) -> Unit,
    onDeckClick: (Long) -> Unit,
    onWordEditClick: (Long, VocabDeckSearchWordData) -> Unit,
    onWordRemoveClick: (Long, VocabDeckSearchWordData) -> Unit
) {

    val groups = searchState.groups

    if (groups.isEmpty()) {
        item(key = "search_placeholder") {
            if (searchState.isLoading) {
                FancyLoading(
                    modifier = Modifier.fillMaxWidth().wrapContentSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = resolveString { vocabDashboard.searchNoResults },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    } else {
        groups.forEach { group ->
            item(key = "search_deck_${group.deckId}") {
                DeckSearchHeaderItem(
                    group = group,
                    onClick = { onDeckClick(group.deckId) }
                )
            }
            items(
                items = group.words,
                key = { "search_word_${it.cardId}" }
            ) { word ->
                WordSearchItem(
                    word = word,
                    onClick = { onWordClick(word) },
                    onEditClick = { onWordEditClick(group.deckId, word) },
                    onRemoveClick = { onWordRemoveClick(group.deckId, word) }
                )
            }
        }
    }

}

@Composable
private fun DeckSearchHeaderItem(
    group: VocabDeckSearchGroupData,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = group.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WordSearchItem(
    word: VocabDeckSearchWordData,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    ListItem(
        content = {
            Text(
                text = formattedVocabStringReading(
                    kanaReading = word.kanaReading,
                    kanjiReading = word.kanjiReading
                )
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
                        contentDescription = resolveString { vocabDashboard.searchEditButton }
                    )
                }
                IconButton(onClick = onRemoveClick) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = resolveString { vocabDashboard.searchRemoveButton }
                    )
                }
            }
        },
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick)
    )
}

@Composable
private fun VocabSearchRemoveWordDialog(
    word: VocabDeckSearchWordData,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit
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
                            kanjiReading = word.kanjiReading
                        )
                    )
                }
            )
        },
        buttons = {
            TextButton(onDismissRequest) {
                Text(resolveString { vocabDashboard.searchRemoveCancel })
            }
            TextButton(onConfirm) {
                Text(resolveString { vocabDashboard.searchRemoveConfirm })
            }
        }
    )
}

@Composable
private fun VocabDashboardSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val interactionSource = remember { MutableInteractionSource() }

    // Two-way sync between the TextFieldState and the external value.
    val queryState = rememberTextFieldState(initialText = query)
    val currentQuery by rememberUpdatedState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(currentQuery) {
        if (queryState.text.toString() != currentQuery) {
            queryState.setTextAndPlaceCursorAtEnd(currentQuery)
        }
    }
    LaunchedEffect(queryState) {
        snapshotFlow { queryState.text.toString() }
            .collect { if (it != currentQuery) currentOnQueryChange(it) }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        IconButton(
            onClick = { onQueryChange("") }
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = resolveString { vocabDashboard.searchClearButton }
            )
        }

        Box(modifier = Modifier.weight(1f)) {

            var isInputFocused by remember { mutableStateOf(false) }

            BasicTextField(
                state = queryState,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isInputFocused = it.isFocused },
                lineLimits = TextFieldLineLimits.SingleLine,
                interactionSource = interactionSource,
                cursorBrush = SolidColor(color),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = KeyboardActionHandler { softwareKeyboardController?.hide() }
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = !isInputFocused && query.isEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    text = resolveString { deckEdit.vocabSearchHint },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

        }

    }

}
