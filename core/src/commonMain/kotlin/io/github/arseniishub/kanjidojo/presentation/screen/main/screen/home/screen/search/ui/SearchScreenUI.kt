package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.core.appData.data.JapaneseWord
import io.github.arseniishub.kanjidojo.presentation.common.CollapsibleContainer
import io.github.arseniishub.kanjidojo.presentation.common.CollapsibleContainerState
import io.github.arseniishub.kanjidojo.presentation.common.JapaneseWordUI
import io.github.arseniishub.kanjidojo.presentation.common.isNearListEnd
import io.github.arseniishub.kanjidojo.presentation.common.rememberCollapsibleContainerState
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.trackItemPosition
import io.github.arseniishub.kanjidojo.presentation.common.ui.AppSearchField
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.HighlightedLetter
import io.github.arseniishub.kanjidojo.presentation.dialog.SaveWordDialog
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreenContract.ScreenState
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

@Composable
fun SearchScreenUI(
    state: State<ScreenState>,
    onSubmitInput: (String) -> Unit,
    onCharacterClick: (String) -> Unit,
    onWordClick: (JapaneseWord) -> Unit,
    onScrolledToEnd: () -> Unit,
) {
    val inputState = rememberTextFieldState()

    LaunchedEffect(Unit) {
        snapshotFlow { inputState.text.toString() }
            .onEach { onSubmitInput(it) }
            .launchIn(this)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        val searchContainerState = rememberCollapsibleContainerState()

        CollapsibleContainer(searchContainerState) {
            InputSection(
                inputState = inputState,
                modifier = Modifier.fillMaxWidth()
                    .align(Alignment.CenterHorizontally),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
        ) {
            val isProgressVisible = remember { derivedStateOf { state.value.isLoading } }
            androidx.compose.animation.AnimatedVisibility(
                visible = isProgressVisible.value,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxSize(),
                    trackColor = MaterialTheme.colorScheme.background,
                )
            }
        }

        ListContent(
            screenState = state.value,
            searchContainerState = searchContainerState,
            onCharacterClick = onCharacterClick,
            onWordClick = onWordClick,
            onScrolledToEnd = onScrolledToEnd,
        )
    }
}

@Composable
private fun InputSection(inputState: TextFieldState, modifier: Modifier) {
    AppSearchField(
        state = inputState,
        hint = resolveString { search.inputHint },
        modifier = modifier.padding(horizontal = 20.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListContent(
    screenState: ScreenState,
    searchContainerState: CollapsibleContainerState,
    onCharacterClick: (String) -> Unit,
    onWordClick: (JapaneseWord) -> Unit,
    onScrolledToEnd: () -> Unit,
) {
    val listState = rememberLazyListState()

    val canLoadMoreWords = remember(screenState) {
        derivedStateOf { screenState.words.value.canLoadMore }
    }

    if (canLoadMoreWords.value) {
        LaunchedEffect(Unit) {
            snapshotFlow { listState.layoutInfo }
                .map { it.isNearListEnd(SearchScreenContract.LOAD_MORE_WORDS_FROM_END_THRESHOLD) }
                .filter { it }
                .collect { onScrolledToEnd() }
        }
    }

    val shouldShowScrollUpButton = remember {
        derivedStateOf { listState.firstVisibleItemIndex > 10 }
    }

    var wordToAddToVocabDeck by remember { mutableStateOf<JapaneseWord?>(null) }
    wordToAddToVocabDeck?.let {
        SaveWordDialog(
            word = it,
            onDismissRequest = { wordToAddToVocabDeck = null },
        )
    }

    Box {
        val contentBottomPadding = remember { mutableStateOf(0.dp) }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(searchContainerState.nestedScrollConnection),
        ) {
            item {
                SearchHeader(
                    text = resolveString { search.charactersTitle(screenState.characters.size) },
                )
            }

            if (screenState.characters.isNotEmpty()) {
                item {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item { Spacer(modifier = Modifier.width(20.dp)) }
                        items(screenState.characters) {
                            HighlightedLetter(
                                letter = it,
                                onClick = onCharacterClick,
                                aspectRatioConstraintOrientation = Orientation.Vertical,
                            )
                        }
                        item { Spacer(modifier = Modifier.width(20.dp)) }
                    }
                }
            }

            val currentWordsState = screenState.words.value

            stickyHeader {
                SearchHeader(
                    text = resolveString { search.wordsTitle(currentWordsState.totalCount) },
                )
            }

            item { Spacer(Modifier.height(8.dp)) }

            itemsIndexed(currentWordsState.items) { index, word ->
                JapaneseWordUI(
                    index = index,
                    word = word,
                    onClick = { onWordClick(word) },
                    onFuriganaClick = onCharacterClick,
                    addWordToVocabDeckClick = { wordToAddToVocabDeck = word },
                )
            }

            item { Spacer(modifier = Modifier.height(contentBottomPadding.value + 16.dp)) }
        }

        AnimatedVisibility(
            visible = shouldShowScrollUpButton.value,
            enter = scaleIn(),
            exit = scaleOut(),
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
                .trackItemPosition { contentBottomPadding.value = it.heightFromScreenBottom },
        ) {
            val coroutineScope = rememberCoroutineScope()
            FloatingActionButton(
                onClick = {
                    coroutineScope.launch { listState.scrollToItem(0) }
                    coroutineScope.launch { searchContainerState.expand() }
                },
            ) {
                Icon(Icons.Default.KeyboardArrowUp, null)
            }
        }
    }
}

@Composable
private fun SearchHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .wrapContentSize(Alignment.CenterStart),
    )
}
