package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.arseniishub.kanjidojo.core.appData.data.JapaneseWord
import io.github.arseniishub.kanjidojo.presentation.common.ExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.PaginationLoadLaunchedEffect
import io.github.arseniishub.kanjidojo.presentation.common.collectAsState
import io.github.arseniishub.kanjidojo.presentation.common.extraSpacer
import io.github.arseniishub.kanjidojo.presentation.common.trackList
import io.github.arseniishub.kanjidojo.presentation.common.ui.LocalOrientation
import io.github.arseniishub.kanjidojo.presentation.common.ui.Orientation
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.KanjiRadicalUI
import io.github.arseniishub.kanjidojo.presentation.dialog.SaveLettersDialog
import io.github.arseniishub.kanjidojo.presentation.dialog.SaveWordDialog
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.LetterInfoData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.infoScreenExpandableSection
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.infoScreenExpandableSentenceSection
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.infoScreenExpandableVocabSection

@Composable
fun LetterInfoUI(
    letterData: LetterInfoData,
    listState: LazyListState,
    listSpacerState: ExtraListSpacerState,
    onFuriganaClick: (String) -> Unit,
    onWordClick: (JapaneseWord) -> Unit,
) {
    var wordToAddToDeck by remember { mutableStateOf<JapaneseWord?>(null) }
    wordToAddToDeck?.let {
        SaveWordDialog(
            word = it,
            onDismissRequest = { wordToAddToDeck = null },
        )
    }

    val kanjiToAddToDeck = (letterData as? LetterInfoData.Kanji)?.character
    var showKanjiAddToDeckDialog by rememberSaveable { mutableStateOf(false) }
    if (showKanjiAddToDeckDialog && kanjiToAddToDeck != null) {
        SaveLettersDialog(
            letters = listOf(kanjiToAddToDeck),
            onSaved = {},
            onDismissRequest = { showKanjiAddToDeckDialog = false },
        )
    }

    val vocabExpanded = rememberSaveable { mutableStateOf(true) }
    val sentencesExpanded = rememberSaveable { mutableStateOf(true) }

    val paginateableData = listOf(
        letterData.vocab to vocabExpanded,
        letterData.sentences to sentencesExpanded,
    )

    PaginationLoadLaunchedEffect(
        listState = listState,
        prefetchDistance = InfoScreenContract.LIST_PREFETCH_DISTANCE,
        paginateableToExpandedStateList = paginateableData,
    )

    val vocab = letterData.vocab.collectAsState()
    val sentences = letterData.sentences.collectAsState()

    val letterHeading: LazyListScope.(LetterInfoData) -> Unit

    when (letterData) {
        is LetterInfoData.Kana -> letterHeading = {
            item {
                LetterInfoKanaHeading(
                    data = letterData,
                )
            }
        }

        is LetterInfoData.Kanji -> {
            val radicalsExpanded = rememberSaveable { mutableStateOf(true) }
            letterHeading = {
                item {
                    LetterInfoKanjiHeading(
                        data = letterData,
                        onAddToDeckClick = { showKanjiAddToDeckDialog = true },
                    )
                }
                val radicalsData = letterData.radicalsSectionData
                infoScreenExpandableSection(
                    headerText = "Radicals",
                    headerCount = radicalsData.radicals.size,
                    expanded = radicalsExpanded,
                    expandedContent = {
                        items(radicalsData.radicals) {
                            KanjiRadicalUI(
                                strokes = radicalsData.strokes,
                                radicalDetails = it,
                                onRadicalClick = onFuriganaClick,
                            )
                        }
                    },
                )
            }
        }
    }

    if (LocalOrientation.current == Orientation.Portrait) {
        LazyColumn(
            state = listState,
            modifier = Modifier.trackList(listSpacerState),
        ) {
            letterHeading(letterData)

            infoScreenExpandableVocabSection(
                expanded = vocabExpanded,
                paginateable = vocab,
                onWordClick = onWordClick,
                onFuriganaClick = onFuriganaClick,
                addWordToVocabDeckClick = { wordToAddToDeck = it },
            )

            infoScreenExpandableSentenceSection(
                expanded = sentencesExpanded,
                paginateable = sentences,
                onFuriganaClick = onFuriganaClick,
            )

            listSpacerState.extraSpacer(this)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .trackList(listSpacerState),
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                letterHeading(letterData)
                listSpacerState.extraSpacer(this)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                infoScreenExpandableVocabSection(
                    expanded = vocabExpanded,
                    paginateable = vocab,
                    onWordClick = onWordClick,
                    onFuriganaClick = onFuriganaClick,
                    addWordToVocabDeckClick = { wordToAddToDeck = it },
                )

                infoScreenExpandableSentenceSection(
                    expanded = sentencesExpanded,
                    paginateable = sentences,
                    onFuriganaClick = onFuriganaClick,
                )

                listSpacerState.extraSpacer(this)
            }
        }
    }
}
