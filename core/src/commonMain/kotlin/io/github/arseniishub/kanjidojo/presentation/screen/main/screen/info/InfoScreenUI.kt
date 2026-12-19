package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.core.appData.Sentence
import io.github.arseniishub.kanjidojo.core.appData.data.JapaneseWord
import io.github.arseniishub.kanjidojo.info_no_data_copy
import io.github.arseniishub.kanjidojo.info_no_data_jisho
import io.github.arseniishub.kanjidojo.info_no_data_letter
import io.github.arseniishub.kanjidojo.info_no_data_vocab
import io.github.arseniishub.kanjidojo.presentation.common.AppListItem
import io.github.arseniishub.kanjidojo.presentation.common.ExpandButton
import io.github.arseniishub.kanjidojo.presentation.common.ExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.FuriganaWordHeadline
import io.github.arseniishub.kanjidojo.presentation.common.JapaneseWordUI
import io.github.arseniishub.kanjidojo.presentation.common.PaginateableState
import io.github.arseniishub.kanjidojo.presentation.common.copyCentered
import io.github.arseniishub.kanjidojo.presentation.common.plainTextClipEntry
import io.github.arseniishub.kanjidojo.presentation.common.rememberExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.theme.Dimens
import io.github.arseniishub.kanjidojo.presentation.common.theme.neutralButtonColors
import io.github.arseniishub.kanjidojo.presentation.common.trackOverlay
import io.github.arseniishub.kanjidojo.presentation.common.ui.ClickableFuriganaText
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.ui.LetterInfoUI
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.ui.VocabInfoUI
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreenUI(
    state: State<ScreenState>,
    onUpButtonClick: () -> Unit,
    onLetterClick: (String) -> Unit,
    onWordClick: (JapaneseWord) -> Unit,
    onDeckEntryMakeDue: (Long) -> Unit,
) {
    ScreenLayout(
        state = state,
        toolbar = {
            TopAppBar(
                title = { Text(text = "") },
                navigationIcon = {
                    IconButton(onClick = onUpButtonClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
            )
        },
        letter = { data, listState, listSpacerState ->
            LetterInfoUI(
                letterData = data,
                listState = listState,
                listSpacerState = listSpacerState,
                onFuriganaClick = onLetterClick,
                onWordClick = onWordClick,
            )
        },
        vocab = { data, listState, listSpacerState ->
            VocabInfoUI(
                vocabData = data,
                listState = listState,
                listSpacerState = listSpacerState,
                onLetterClick = onLetterClick,
                onWordClick = onWordClick,
                onDeckEntryMakeDue = onDeckEntryMakeDue,
            )
        },
        noData = {
            val searchTerm: String
            val message: String

            when (it) {
                is InfoScreenData.Letter -> {
                    searchTerm = it.letter
                    message = stringResource(Res.string.info_no_data_letter, it.letter)
                }

                is InfoScreenData.Vocab -> {
                    searchTerm = it.kanjiReading ?: it.kanaReading ?: it.id!!.toString()
                    message = stringResource(Res.string.info_no_data_vocab, searchTerm)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentWidth()
                    .width(Dimens.ScreenWidth)
                    .padding(Dimens.ContentPadding),
            ) {
                Text(
                    text = message,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                val clipboard = LocalClipboard.current
                val coroutineScope = rememberCoroutineScope()
                Button(
                    onClick = { coroutineScope.launch { clipboard.setClipEntry(plainTextClipEntry(searchTerm)) } },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.neutralButtonColors(),
                ) {
                    Text(text = stringResource(Res.string.info_no_data_copy))
                }

                val uriHandler = LocalUriHandler.current
                Button(
                    onClick = {
                        uriHandler.openUri(InfoScreenContract.getJishoSearchUrl(searchTerm))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.neutralButtonColors(),
                ) {
                    Text(text = stringResource(Res.string.info_no_data_jisho))
                }
            }
        },
    )
}

@Composable
private fun ScreenLayout(
    state: State<ScreenState>,
    toolbar: @Composable () -> Unit,
    letter: @Composable (LetterInfoData, LazyListState, ExtraListSpacerState) -> Unit,
    vocab: @Composable (VocabInfoData, LazyListState, ExtraListSpacerState) -> Unit,
    noData: @Composable (InfoScreenData) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val listState = rememberLazyListState()

    val extraListSpacerState = rememberExtraListSpacerState()

    val shouldShowScrollButton = remember {
        derivedStateOf { listState.firstVisibleItemIndex != 0 }
    }

    Scaffold(
        topBar = { toolbar() },
        floatingActionButton = {
            AnimatedVisibility(
                visible = shouldShowScrollButton.value,
                enter = scaleIn(),
                exit = scaleOut(),
                modifier = Modifier.trackOverlay(extraListSpacerState),
            ) {
                FloatingActionButton(
                    onClick = { coroutineScope.launch { listState.scrollToItem(0) } },
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = null)
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) {
        AnimatedContent(
            targetState = state.value,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
        ) { screenState ->

            when (screenState) {
                ScreenState.Loading -> {
                    LoadingState()
                }

                is ScreenState.NoData -> {
                    noData(screenState.data)
                }

                is ScreenState.Loaded.Letter -> {
                    letter(screenState.data, listState, extraListSpacerState)
                }

                is ScreenState.Loaded.Vocab -> {
                    vocab(screenState.data, listState, extraListSpacerState)
                }
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        CircularProgressIndicator()
    }
}

@OptIn(ExperimentalFoundationApi::class)
fun LazyListScope.infoScreenExpandableSection(
    headerText: String,
    headerCount: Int?,
    expanded: MutableState<Boolean>,
    onHeaderClick: (() -> Unit)? = null,
    expandedContent: LazyListScope.() -> Unit,
) {
    stickyHeader {
        ExpandableSectionHeader(headerText, headerCount, expanded, onHeaderClick)
    }

    if (expanded.value) {
        expandedContent()
    }
}

private fun <T> LazyListScope.paginateableContent(
    paginateable: PaginateableState<T>,
    item: @Composable (Int, T) -> Unit,
) {
    itemsIndexed(paginateable.list) { index, listItem -> item(index, listItem) }

    if (paginateable.canLoadMore) {
        item {
            CircularProgressIndicator(
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .wrapContentSize(),
            )
        }
    }
}

@Composable
private fun ExpandableSectionHeader(
    headerText: String,
    headerCount: Int?,
    expanded: MutableState<Boolean>,
    onHeaderClick: (() -> Unit)?,
) {
    val toggleExpanded = onHeaderClick ?: { expanded.value = expanded.value.not() }

    AppListItem(
        headlineContent = {
            Text(
                // null count: content not loaded yet — show the bare title.
                text = headerCount?.let { "$headerText ($it)" } ?: headerText,
                style = MaterialTheme.typography.titleMedium.copyCentered(),
            )
        },
        trailingContent = {
            ExpandButton(
                expanded = expanded.value,
                onClick = toggleExpanded,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.offset(2.dp),
            )
        },
        onClick = toggleExpanded,
    )
}

fun LazyListScope.infoScreenExpandableVocabSection(
    expanded: MutableState<Boolean>,
    paginateable: PaginateableState<JapaneseWord>,
    onWordClick: (JapaneseWord) -> Unit,
    addWordToVocabDeckClick: (JapaneseWord) -> Unit,
    onFuriganaClick: (String) -> Unit,
) {
    infoScreenExpandableSection(
        headerText = "Vocab",
        headerCount = paginateable.total,
        expanded = expanded,
        expandedContent = {
            paginateableContent(
                paginateable = paginateable,
                item = { index, word ->
                    JapaneseWordUI(
                        index = index,
                        headline = {
                            SelectionContainer {
                                FuriganaWordHeadline(
                                    reading = word.reading,
                                    glossary = word.combinedGlossary(),
                                    onFuriganaClick = onFuriganaClick,
                                )
                            }
                        },
                        onClick = { onWordClick(word) },
                        addWordToVocabDeckClick = { addWordToVocabDeckClick(word) },
                    )
                },
            )
        },
    )
}

fun LazyListScope.infoScreenExpandableSentenceSection(
    expanded: MutableState<Boolean>,
    paginateable: PaginateableState<Sentence>,
    onFuriganaClick: (String) -> Unit,
) {
    infoScreenExpandableSection(
        headerText = "Sentences",
        // No count query: the header grows with the loaded pages.
        headerCount = paginateable.list.size,
        expanded = expanded,
        expandedContent = {
            paginateableContent(
                paginateable = paginateable,
                item = { index, sentence ->
                    AppListItem(
                        headlineContent = {
                            InfoScreenNumberedFuriganaRow(
                                index = index,
                                supporting = {
                                    SelectionContainer {
                                        Text(
                                            text = sentence.translation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            ) {
                                ClickableFuriganaText(
                                    furiganaString = sentence.furigana,
                                    onClick = onFuriganaClick,
                                )
                            }
                        },
                    )
                },
            )
        },
    )
}

@Composable
fun InfoScreenPaddedListIndex(i: Int) {
    Text(text = (i + 1).toString())
}

// Row with the index number to the left of a furigana headline (and optional
// supporting text). The number sits vertically centered on the row, in a fixed
// slot so the content column starts at the same x regardless of digit count.
@Composable
fun InfoScreenNumberedFuriganaRow(
    index: Int,
    supporting: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = (index + 1).toString(),
            // Right-aligned in a fixed slot: the content column starts at the
            // same x for any digit count, and the number-to-content gap stays
            // constant instead of growing for single digits.
            modifier = Modifier.width(20.dp),
            textAlign = TextAlign.End,
        )
        Column(modifier = Modifier.weight(1f).padding(start = Dimens.SpacingMid)) {
            content()
            supporting?.let { it() }
        }
    }
}
