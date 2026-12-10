package ua.syt0r.kanji.presentation.screen.main.screen.info.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ktor.http.URLProtocol
import io.ktor.http.appendPathSegments
import io.ktor.http.buildUrl
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ua.syt0r.kanji.Res
import ua.syt0r.kanji.baseline_open_in_new_24
import ua.syt0r.kanji.core.app_data.VocabSimilarWordNote
import ua.syt0r.kanji.core.app_data.data.JapaneseWord
import ua.syt0r.kanji.core.app_data.data.VocabReading
import ua.syt0r.kanji.core.app_data.data.formattedFurigana
import ua.syt0r.kanji.core.japanese.isKanji
import ua.syt0r.kanji.info_manual_word_note
import ua.syt0r.kanji.presentation.common.AppListItem
import ua.syt0r.kanji.presentation.common.ExtraListSpacerState
import ua.syt0r.kanji.presentation.common.ExtraSpacer
import ua.syt0r.kanji.presentation.common.FuriganaWordHeadline
import ua.syt0r.kanji.presentation.common.PaginationLoadLaunchedEffect
import ua.syt0r.kanji.core.srs.SrsItemStatus
import ua.syt0r.kanji.presentation.common.collectAsState
import ua.syt0r.kanji.presentation.common.theme.Dimens
import ua.syt0r.kanji.presentation.common.theme.extraColorScheme
import ua.syt0r.kanji.presentation.common.theme.neutralTextButtonColors
import ua.syt0r.kanji.presentation.common.trackList
import ua.syt0r.kanji.presentation.common.ui.FuriganaText
import ua.syt0r.kanji.presentation.common.ui.LocalOrientation
import ua.syt0r.kanji.presentation.common.ui.Orientation
import ua.syt0r.kanji.presentation.common.ui.kanji.HighlightedLetter
import ua.syt0r.kanji.presentation.dialog.SaveWordDialog
import ua.syt0r.kanji.presentation.screen.main.screen.info.InfoScreenContract
import ua.syt0r.kanji.presentation.screen.main.screen.info.InfoScreenPaddedListIndex
import ua.syt0r.kanji.presentation.screen.main.screen.info.VocabInfoData
import ua.syt0r.kanji.presentation.screen.main.screen.info.infoScreenExpandableSection
import ua.syt0r.kanji.presentation.screen.main.screen.info.infoScreenExpandableSentenceSection

@Composable
fun VocabInfoUI(
    vocabData: VocabInfoData,
    listState: LazyListState,
    listSpacerState: ExtraListSpacerState,
    onLetterClick: (String) -> Unit,
    onWordClick: (JapaneseWord) -> Unit,
    onDeckEntryMakeDue: (Long) -> Unit
) {

    val senseExpanded = rememberSaveable { mutableStateOf(true) }
    val lettersExpanded = rememberSaveable { mutableStateOf(true) }
    val decksExpanded = rememberSaveable { mutableStateOf(true) }
    // Collapsed by default — the only section that starts collapsed; the notes
    // are reference material, not something to read on every word.
    val similarWordsExpanded = rememberSaveable { mutableStateOf(false) }
    val sentencesExpanded = rememberSaveable { mutableStateOf(true) }
    val sentences = vocabData.sentences.collectAsState()

    PaginationLoadLaunchedEffect(
        listState = listState,
        prefetchDistance = InfoScreenContract.ListPrefetchDistance,
        loadMore = { vocabData.sentences.loadMore() }
    )

    when (LocalOrientation.current) {
        Orientation.Portrait -> {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .trackList(listSpacerState)
            ) {

                item { VocabReadingSection(vocabData.word, vocabData.manuallyAdded) }

                expandableSenseSection(
                    senseList = vocabData.senseList,
                    expanded = senseExpanded
                )

                expandableVocabLettersSection(
                    reading = vocabData.word.reading,
                    onLetterClick = onLetterClick,
                    expanded = lettersExpanded
                )

                expandableDecksSection(
                    decks = vocabData.decks,
                    wordReading = vocabData.word.reading,
                    expanded = decksExpanded,
                    onMakeDue = onDeckEntryMakeDue
                )

                expandableSimilarWordsSection(
                    similarWords = vocabData.similarWords,
                    wordMeaning = vocabData.word.glossary.firstOrNull().orEmpty(),
                    expanded = similarWordsExpanded,
                    onWordClick = onWordClick,
                    onFuriganaClick = onLetterClick
                )

                infoScreenExpandableSentenceSection(
                    expanded = sentencesExpanded,
                    paginateable = sentences,
                    onFuriganaClick = onLetterClick
                )

                listSpacerState.ExtraSpacer(this)

            }
        }

        Orientation.Landscape -> {

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .trackList(listSpacerState)
            ) {

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    item { VocabReadingSection(vocabData.word, vocabData.manuallyAdded) }

                    expandableSenseSection(
                        senseList = vocabData.senseList,
                        expanded = senseExpanded
                    )

                    expandableVocabLettersSection(
                        reading = vocabData.word.reading,
                        onLetterClick = onLetterClick,
                        expanded = lettersExpanded
                    )

                    expandableDecksSection(
                        decks = vocabData.decks,
                        wordReading = vocabData.word.reading,
                        expanded = decksExpanded,
                        onMakeDue = onDeckEntryMakeDue
                    )

                    expandableSimilarWordsSection(
                        similarWords = vocabData.similarWords,
                        wordMeaning = vocabData.word.glossary.firstOrNull().orEmpty(),
                        expanded = similarWordsExpanded,
                        onWordClick = onWordClick,
                        onFuriganaClick = onLetterClick
                    )

                    listSpacerState.ExtraSpacer(this)
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {

                    infoScreenExpandableSentenceSection(
                        expanded = sentencesExpanded,
                        paginateable = sentences,
                        onFuriganaClick = onLetterClick
                    )

                    listSpacerState.ExtraSpacer(this)

                }

            }
        }
    }

}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VocabReadingSection(word: JapaneseWord, manuallyAdded: Boolean) {

    var showAddToDeckDialog by rememberSaveable { mutableStateOf(false) }
    if (showAddToDeckDialog) {
        SaveWordDialog(
            word = word,
            onDismissRequest = { showAddToDeckDialog = false }
        )
    }

    val uriHandler = LocalUriHandler.current

    val reading = word.reading
    val readingStyle = MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        SelectionContainer {
            when {
                reading.furigana != null -> {
                    FuriganaText(
                        furiganaString = reading.furigana,
                        textStyle = readingStyle
                    )
                }

                reading.kanjiReading != null -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = reading.kanjiReading,
                        style = readingStyle
                    )
                    Text(
                        text = reading.kanaReading,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }

                else -> {
                    Text(
                        text = reading.kanaReading,
                        style = readingStyle
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = { showAddToDeckDialog = true },
                colors = ButtonDefaults.neutralTextButtonColors()
            ) {
                Text("Add to deck", Modifier.padding(end = 8.dp))
                Icon(Icons.Default.Add, null)
            }

            TextButton(
                onClick = {
                    val searchTerm = reading.kanjiReading ?: reading.kanaReading
                    uriHandler.openUri(InfoScreenContract.getJishoSearchUrl(searchTerm))
                },
                colors = ButtonDefaults.neutralTextButtonColors()
            ) {
                Text("Jisho", Modifier.padding(end = 8.dp))
                Icon(painterResource(Res.drawable.baseline_open_in_new_24), null)
            }
        }

        if (manuallyAdded) {
            Text(
                text = stringResource(Res.string.info_manual_word_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

    }
}


@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.expandableVocabLettersSection(
    reading: VocabReading,
    onLetterClick: (String) -> Unit,
    expanded: MutableState<Boolean>
) {

    val text = reading.kanjiReading ?: reading.kanaReading
    val letters = text.filter { it.isKanji() }.map { it.toString() }.distinct()
    if (letters.isEmpty()) return

    infoScreenExpandableSection(
        headerText = "Letters",
        headerCount = letters.size,
        expanded = expanded,
        expandedContent = {
            item {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    letters.forEach {
                        HighlightedLetter(
                            letter = it,
                            onClick = onLetterClick
                        )
                    }
                }
            }
        }
    )
}

private fun LazyListScope.expandableDecksSection(
    decks: List<VocabInfoData.DeckState>,
    wordReading: VocabReading,
    expanded: MutableState<Boolean>,
    onMakeDue: (Long) -> Unit
) {
    if (decks.isEmpty()) return

    infoScreenExpandableSection(
        headerText = "Decks",
        headerCount = decks.size,
        expanded = expanded,
        expandedContent = {
            itemsIndexed(decks) { _, deck ->
                DeckStateRow(
                    deck = deck,
                    wordReading = wordReading,
                    onMakeDue = onMakeDue
                )
            }
        }
    )
}

@Composable
private fun DeckStateRow(
    deck: VocabInfoData.DeckState,
    wordReading: VocabReading,
    onMakeDue: (Long) -> Unit
) {

    val statusColor = when (deck.status) {
        SrsItemStatus.New -> MaterialTheme.extraColorScheme.new
        SrsItemStatus.Review -> MaterialTheme.extraColorScheme.due
        SrsItemStatus.Done -> MaterialTheme.extraColorScheme.success
    }

    val entryForm = listOfNotNull(
        deck.entryKanji?.takeIf { it.isNotBlank() },
        deck.entryKana
    ).joinToString(" ")
    val wordForm = listOfNotNull(
        wordReading.kanjiReading?.takeIf { it.isNotBlank() },
        wordReading.kanaReading
    ).joinToString(" ")

    AppListItem(
        // uniform height so rows with and without the make-due button match
        modifier = Modifier.defaultMinSize(minHeight = 64.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        rowContent = {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(statusColor, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = deck.deckTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entryForm != wordForm) {
                    Text(
                        text = entryForm,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (deck.status != SrsItemStatus.Review) {
                // smaller than the default icon button, so the row stays compact
                IconButton(
                    onClick = { onMakeDue(deck.entryId) },
                    modifier = Modifier.size(Dimens.IconButton)
                ) {
                    Icon(Icons.Default.AccessTime, contentDescription = null)
                }
            }
        }
    )
}

private fun LazyListScope.expandableSimilarWordsSection(
    similarWords: List<VocabSimilarWordNote>,
    wordMeaning: String,
    expanded: MutableState<Boolean>,
    onWordClick: (JapaneseWord) -> Unit,
    onFuriganaClick: (String) -> Unit
) {
    if (similarWords.isEmpty()) return

    infoScreenExpandableSection(
        headerText = "Similar words",
        headerCount = similarWords.size,
        expanded = expanded,
        expandedContent = {
            itemsIndexed(similarWords) { i, similar ->
                SimilarWordListItem(
                    index = i,
                    similar = similar,
                    wordMeaning = wordMeaning,
                    onWordClick = onWordClick,
                    onFuriganaClick = onFuriganaClick
                )
            }
        }
    )
}

@Composable
private fun SimilarWordListItem(
    index: Int,
    similar: VocabSimilarWordNote,
    wordMeaning: String,
    onWordClick: (JapaneseWord) -> Unit,
    onFuriganaClick: (String) -> Unit
) {
    val word = similar.word
    // The curated sense's glosses when available; falls back to the similar
    // word's (or the viewed word's) first gloss for rows without one. The
    // headline is capped to a single line, so a long sense is ellipsized at
    // the line width rather than wrapping.
    val gloss = similar.senseGloss
        ?: word?.glossary?.firstOrNull()
        ?: wordMeaning
    if (word != null) {
        // Note about another word: furigana form + sense gloss for context, the
        // row opens that word's info screen.
        AppListItem(
            leadingContent = { InfoScreenPaddedListIndex(index) },
            headlineContent = {
                SelectionContainer {
                    FuriganaWordHeadline(
                        reading = word.reading,
                        glossary = gloss,
                        onFuriganaClick = onFuriganaClick,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            supportingContent = { SimilarWordNoteText(similar) },
            onClick = { onWordClick(word) }
        )
    } else {
        // Note about an alternative spelling of the viewed word itself — nothing
        // to navigate to. Rendered like the cross-word rows: the variant's
        // furigana form + its own sense gloss on one line, the difference below.
        val variantReading = similar.variantReading
        AppListItem(
            leadingContent = { InfoScreenPaddedListIndex(index) },
            headlineContent = {
                SelectionContainer {
                    if (variantReading != null) {
                        FuriganaWordHeadline(
                            reading = variantReading,
                            glossary = gloss,
                            onFuriganaClick = onFuriganaClick,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = listOfNotNull(
                                similar.variantForm,
                                gloss.takeIf { it.isNotBlank() }
                            ).joinToString("・"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            supportingContent = { SimilarWordNoteText(similar) }
        )
    }
}

@Composable
private fun SimilarWordNoteText(similar: VocabSimilarWordNote) {
    SelectionContainer {
        // Top padding separates the difference description from the headline
        // above it; the headline is a single line now, so without this the note
        // sits tight against it.
        Column(modifier = Modifier.padding(top = Dimens.SpacingMid)) {
            Text(similar.note)
            // Examples live in their own column of the curated data; render
            // them as a separate, visually distinct line so the difference
            // description stays clean and scannable.
            similar.examples?.takeIf { it.isNotBlank() }?.let { examples ->
                Text(
                    text = examples,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun LazyListScope.expandableSenseSection(
    senseList: List<VocabInfoData.Sense>,
    expanded: MutableState<Boolean>
) {
    infoScreenExpandableSection(
        headerText = "Sense",
        headerCount = senseList.size,
        expanded = expanded,
        expandedContent = {
            itemsIndexed(senseList) { i, sense ->

                val supportingContent: @Composable (() -> Unit)? = when {
                    sense.pos != null || sense.isVulgar -> {
                        {
                            Column {
                                sense.pos?.let { Text(it) }
                                if (sense.isVulgar) {
                                    Text(
                                        text = "vulgar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        null
                    }
                }

                AppListItem(
                    leadingContent = { InfoScreenPaddedListIndex(i) },
                    headlineContent = { SelectionContainer { Text(sense.glossary) } },
                    supportingContent = supportingContent
                )

            }
        }
    )
}


