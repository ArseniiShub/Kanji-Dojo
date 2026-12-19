package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.ui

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.baseline_open_in_new_24
import io.github.arseniishub.kanjidojo.core.app_data.VocabSimilarGroup
import io.github.arseniishub.kanjidojo.core.app_data.VocabSimilarMember
import io.github.arseniishub.kanjidojo.core.app_data.VocabSimilarWords
import io.github.arseniishub.kanjidojo.core.app_data.data.JapaneseWord
import io.github.arseniishub.kanjidojo.core.app_data.data.VocabReading
import io.github.arseniishub.kanjidojo.core.japanese.isKanji
import io.github.arseniishub.kanjidojo.info_manual_word_note
import io.github.arseniishub.kanjidojo.presentation.common.AppListItem
import io.github.arseniishub.kanjidojo.presentation.common.ExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.ExtraSpacer
import io.github.arseniishub.kanjidojo.presentation.common.FuriganaWordHeadline
import io.github.arseniishub.kanjidojo.presentation.common.PaginationLoadLaunchedEffect
import io.github.arseniishub.kanjidojo.core.srs.SrsItemStatus
import io.github.arseniishub.kanjidojo.presentation.common.collectAsState
import io.github.arseniishub.kanjidojo.presentation.common.theme.Dimens
import io.github.arseniishub.kanjidojo.presentation.common.theme.extraColorScheme
import io.github.arseniishub.kanjidojo.presentation.common.theme.neutralTextButtonColors
import io.github.arseniishub.kanjidojo.presentation.common.trackList
import io.github.arseniishub.kanjidojo.presentation.common.ui.FuriganaText
import io.github.arseniishub.kanjidojo.presentation.common.ui.LocalOrientation
import io.github.arseniishub.kanjidojo.presentation.common.ui.Orientation
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.HighlightedLetter
import io.github.arseniishub.kanjidojo.presentation.dialog.SaveWordDialog
import io.github.arseniishub.kanjidojo.presentation.screen.main.LocalShowSnackbar
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenNumberedFuriganaRow
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenPaddedListIndex
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.VocabInfoData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.infoScreenExpandableSection
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.infoScreenExpandableSentenceSection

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
    val homophonesExpanded = rememberSaveable { mutableStateOf(false) }
    val similarMeaningsExpanded = rememberSaveable { mutableStateOf(false) }
    var homophones by remember(vocabData.word.id) {
        mutableStateOf<List<JapaneseWord>?>(null)
    }
    val showSnackbar = LocalShowSnackbar.current
    val scope = rememberCoroutineScope()
    // Loading happens on click: an empty result must not open an empty section.
    val onHomophonesHeaderClick: () -> Unit = {
        when {
            homophonesExpanded.value -> homophonesExpanded.value = false
            homophones?.isEmpty() == true -> showSnackbar("No homophones found")
            else -> scope.launch {
                val list = homophones ?: vocabData.loadHomophones().also { homophones = it }
                if (list.isEmpty()) showSnackbar("No homophones found")
                else homophonesExpanded.value = true
            }
        }
    }
    // Back-navigation restores the expanded flag (rememberSaveable) but the
    // lazily loaded list is plain remember state and comes back null, which
    // would render the section expanded-but-empty. Reload on restore; an
    // empty result collapses instead of opening an empty section (same
    // semantics as the header click).
    LaunchedEffect(vocabData.word.id) {
        if (homophonesExpanded.value && homophones == null) {
            val list = vocabData.loadHomophones()
            homophones = list
            if (list.isEmpty()) homophonesExpanded.value = false
        }
    }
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

                expandableHomophonesSection(
                    homophones = homophones,
                    expanded = homophonesExpanded,
                    onHeaderClick = onHomophonesHeaderClick,
                    onWordClick = onWordClick,
                    onFuriganaClick = onLetterClick
                )

                expandableSimilarMeaningsSection(
                    similarWords = vocabData.similarWords,
                    wordReading = vocabData.word.reading,
                    expanded = similarMeaningsExpanded,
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

                    expandableHomophonesSection(
                        homophones = homophones,
                        expanded = homophonesExpanded,
                        onHeaderClick = onHomophonesHeaderClick,
                        onWordClick = onWordClick,
                        onFuriganaClick = onLetterClick
                    )

                    expandableSimilarMeaningsSection(
                        similarWords = vocabData.similarWords,
                        wordReading = vocabData.word.reading,
                        expanded = similarMeaningsExpanded,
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

private fun LazyListScope.expandableHomophonesSection(
    homophones: List<JapaneseWord>?,
    expanded: MutableState<Boolean>,
    onHeaderClick: () -> Unit,
    onWordClick: (JapaneseWord) -> Unit,
    onFuriganaClick: (String) -> Unit
) {
    infoScreenExpandableSection(
        headerText = "Homophones",
        headerCount = homophones?.size,
        expanded = expanded,
        onHeaderClick = onHeaderClick,
        expandedContent = {
            itemsIndexed(homophones.orEmpty()) { index, word ->
                val glossary = word.glossary.joinToString()
                AppListItem(
                    headlineContent = {
                        InfoScreenNumberedFuriganaRow(
                            index = index,
                        ) {
                            SelectionContainer {
                                FuriganaWordHeadline(
                                    reading = word.reading,
                                    glossary = glossary,
                                    onFuriganaClick = onFuriganaClick
                                )
                            }
                        }
                    },
                    onClick = { onWordClick(word) }
                )
            }
        }
    )
}

private fun LazyListScope.expandableSimilarMeaningsSection(
    similarWords: VocabSimilarWords,
    wordReading: VocabReading,
    expanded: MutableState<Boolean>,
    onWordClick: (JapaneseWord) -> Unit,
    onFuriganaClick: (String) -> Unit
) {
    if (similarWords.groups.isEmpty()) return

    infoScreenExpandableSection(
        headerText = "Similar meanings",
        headerCount = similarWords.groups.sumOf { it.members.size },
        expanded = expanded,
        expandedContent = {
            // Member rows keep a continuous index across all groups.
            var memberIndex = 0
            similarWords.groups.forEach { group ->
                item { SimilarMeaningGroupHeader(group, wordReading, onFuriganaClick) }
                val members = group.members
                for (i in members.indices) {
                    val index = memberIndex
                    memberIndex++
                    item {
                        SimilarWordMemberListItem(
                            index = index,
                            member = members[i],
                            onWordClick = onWordClick,
                            onFuriganaClick = onFuriganaClick
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun SimilarMeaningGroupHeader(
    group: VocabSimilarGroup,
    wordReading: VocabReading,
    onFuriganaClick: (String) -> Unit
) {
    // Card separates the group anchor (viewed word + sense + description) from member rows.
    Column(
        modifier = Modifier
            .padding(
                horizontal = Dimens.ContentPaddingSmall,
                vertical = Dimens.SpacingMid
            )
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            )
            .padding(Dimens.SpacingBig)
    ) {
        SelectionContainer {
            FuriganaWordHeadline(
                reading = wordReading,
                glossary = group.senseGloss.orEmpty(),
                onFuriganaClick = onFuriganaClick
            )
        }
        group.description?.let { description ->
            SelectionContainer {
                Text(
                    text = description,
                    modifier = Modifier.padding(top = Dimens.SpacingMid)
                )
            }
        }
        group.examples?.let { examples ->
            SelectionContainer {
                SimilarExampleText(examples)
            }
        }
    }
}

@Composable
private fun SimilarWordMemberListItem(
    index: Int,
    member: VocabSimilarMember,
    onWordClick: (JapaneseWord) -> Unit,
    onFuriganaClick: (String) -> Unit
) {
    val word = member.word
    // Curated sense gloss, falling back to the first gloss; ellipsized to one line.
    val gloss = member.senseGloss
        ?: word.glossary.firstOrNull()
        .orEmpty()
    AppListItem(
        headlineContent = {
            InfoScreenNumberedFuriganaRow(
                index = index,
                supporting = member.description?.let { description ->
                    { SimilarWordMemberNoteText(description, member.examples) }
                }
            ) {
                SelectionContainer {
                    FuriganaWordHeadline(
                        reading = word.reading,
                        glossary = gloss,
                        onFuriganaClick = onFuriganaClick,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        onClick = { onWordClick(word) }
    )
}

@Composable
private fun SimilarWordMemberNoteText(description: String, examples: String?) {
    SelectionContainer {
        // Top padding keeps the note off the single-line headline.
        Column(modifier = Modifier.padding(top = Dimens.SpacingMid)) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SimilarExampleText(examples)
        }
    }
}

@Composable
private fun SimilarExampleText(examples: String?) {
    examples?.takeIf { it.isNotBlank() }?.let { examples ->
        Text(
            text = examples,
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Dimens.SpacingSmall)
        )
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


