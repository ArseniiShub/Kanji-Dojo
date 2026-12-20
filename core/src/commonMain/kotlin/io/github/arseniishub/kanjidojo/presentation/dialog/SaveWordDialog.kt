package io.github.arseniishub.kanjidojo.presentation.dialog

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.core.appData.data.JapaneseWord
import io.github.arseniishub.kanjidojo.core.appData.data.formattedVocabStringReading
import io.github.arseniishub.kanjidojo.core.srs.SrsCardRepository
import io.github.arseniishub.kanjidojo.core.srs.SrsItemStatus
import io.github.arseniishub.kanjidojo.core.srs.VocabSrsManager
import io.github.arseniishub.kanjidojo.core.userData.database.VocabCardData
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.common.AppCheckBox
import io.github.arseniishub.kanjidojo.presentation.common.AppListItem
import io.github.arseniishub.kanjidojo.presentation.common.MultiplatformDialog
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.theme.extraColorScheme
import io.github.arseniishub.kanjidojo.presentation.common.ui.FilledTextField
import io.github.arseniishub.kanjidojo.save_word_dialog_button_add
import io.github.arseniishub.kanjidojo.save_word_dialog_button_cancel
import io.github.arseniishub.kanjidojo.save_word_dialog_button_remove
import io.github.arseniishub.kanjidojo.save_word_dialog_completed_removed_message
import io.github.arseniishub.kanjidojo.save_word_dialog_completed_state_message
import io.github.arseniishub.kanjidojo.save_word_dialog_create_deck_button
import io.github.arseniishub.kanjidojo.save_word_dialog_create_deck_title_hint
import io.github.arseniishub.kanjidojo.save_word_dialog_removing_state_message
import io.github.arseniishub.kanjidojo.save_word_dialog_save_with_kanji
import io.github.arseniishub.kanjidojo.save_word_dialog_saving_state_message
import io.github.arseniishub.kanjidojo.save_word_dialog_title
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private fun JapaneseWord.toCardData() = VocabCardData(
    kanjiReading = reading.kanjiReading,
    kanaReading = reading.kanaReading,
    // No stored meaning: the card keeps its dictionary id and the meaning is
    // resolved from the dictionary at display time — the same mode the edit
    // screen's "use dictionary meaning" option produces
    meaning = null,
    dictionaryWordId = id,
)

@Composable
fun SaveWordDialog(word: JapaneseWord, onDismissRequest: () -> Unit) {
    SaveWordDialog(
        cardData = word.toCardData(),
        onDismissRequest = onDismissRequest,
    )
}

@Composable
fun SaveWordDialog(cardData: VocabCardData, onDismissRequest: () -> Unit, onSaved: () -> Unit = {}) {
    val dialogState = rememberDialogState(cardData)

    MultiplatformDialog(
        onDismissRequest = onDismissRequest,
        title = {
            // The title follows the "save with kanji" toggle, so the user sees the
            // exact form the card will be saved in
            val effective = dialogState.effectiveCardData
            val label = effective.run { formattedVocabStringReading(kanaReading, kanjiReading) }
            Text(
                text = stringResource(Res.string.save_word_dialog_title, label),
            )
        },
        paddedContent = false,
        content = {
            AnimatedContent(
                targetState = dialogState.state.value,
                modifier = Modifier.fillMaxWidth(),
            ) {
                DialogContent(
                    state = it,
                    onSaved = {
                        onDismissRequest()
                        onSaved()
                    },
                    createNewDeck = { dialogState.createNewDeck() },
                )
            }
        },
        buttons = {
            // Single row: the "save with kanji" option (left, aligned with the deck
            // names above) and the action buttons (right). It lives here instead of
            // the deck list, so it does not take vertical space.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (dialogState.canToggleKanji) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clickable(onClick = { dialogState.toggleKanji() })
                            .padding(vertical = 8.dp),
                    ) {
                        AppCheckBox(checked = dialogState.saveWithKanji.value)
                        Text(
                            text = stringResource(Res.string.save_word_dialog_save_with_kanji),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onDismissRequest) {
                    Text(
                        text = stringResource(Res.string.save_word_dialog_button_cancel),
                    )
                }
                val isAddButtonEnabled = remember {
                    derivedStateOf {
                        dialogState.state.value.let {
                            (it is AddingState.SelectingDeck && it.selectedDeck.value != null) ||
                                (it is AddingState.CreateNewDeck && it.title.value.isNotEmpty())
                        }
                    }
                }
                val isRemovingSelectedDeck = remember {
                    derivedStateOf {
                        val state = dialogState.state.value
                        state is AddingState.SelectingDeck &&
                            state.decks.firstOrNull { it.id == state.selectedDeck.value }?.srsStatus != null
                    }
                }
                TextButton(
                    onClick = { dialogState.save() },
                    enabled = isAddButtonEnabled.value,
                ) {
                    Text(
                        text = stringResource(
                            if (isRemovingSelectedDeck.value) {
                                Res.string.save_word_dialog_button_remove
                            } else {
                                Res.string.save_word_dialog_button_add
                            },
                        ),
                    )
                }
            }
        },
    )
}

@Composable
private fun DialogContent(state: AddingState, onSaved: () -> Unit, createNewDeck: () -> Unit) {
    when (state) {
        AddingState.Loading -> {
            CircularProgressIndicator(Modifier.fillMaxWidth().wrapContentWidth())
        }

        is AddingState.SelectingDeck -> {
            Column {
                AppListItem(
                    headlineContent = {
                        Text(stringResource(Res.string.save_word_dialog_create_deck_button))
                    },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                    onClick = createNewDeck,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.decks.forEach { deck ->
                    AppListItem(
                        headlineContent = { Text(deck.title) },
                        leadingContent = deck.srsStatus?.let { status ->
                            { SrsStatusDot(status) }
                        },
                        trailingContent = {
                            if (deck.id == state.selectedDeck.value) {
                                Icon(Icons.Default.Check, null)
                            }
                        },
                        onClick = { state.selectedDeck.value = deck.id },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        is AddingState.CreateNewDeck -> {
            AppListItem(
                headlineContent = {
                    FilledTextField(
                        value = state.title.value,
                        onValueChange = { state.title.value = it },
                        modifier = Modifier.fillMaxWidth(),
                        hintContent = {
                            Text(
                                text = stringResource(Res.string.save_word_dialog_create_deck_title_hint),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        },
                    )
                },
            )
        }

        is AddingState.Saving -> {
            Text(
                text = stringResource(
                    if (state.removing) {
                        Res.string.save_word_dialog_removing_state_message
                    } else {
                        Res.string.save_word_dialog_saving_state_message
                    },
                ),
                modifier = Modifier.fillMaxWidth().wrapContentWidth(),
            )
        }

        is AddingState.Completed -> {
            Row(
                modifier = Modifier.fillMaxWidth().wrapContentWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(
                        if (state.removed) {
                            Res.string.save_word_dialog_completed_removed_message
                        } else {
                            Res.string.save_word_dialog_completed_state_message
                        },
                    ),
                )
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .background(MaterialTheme.extraColorScheme.success, CircleShape)
                        .size(24.dp)
                        .padding(2.dp),
                )
            }
            LaunchedEffect(Unit) {
                delay(600)
                onSaved()
            }
        }
    }
}

private sealed interface AddingState {
    data object Loading : AddingState

    data class SelectingDeck(val decks: List<AddingDeckInfo>, val selectedDeck: MutableState<Long?>) : AddingState

    data class CreateNewDeck(val title: MutableState<String>) : AddingState

    data class Saving(val removing: Boolean) : AddingState
    data class Completed(val removed: Boolean) : AddingState
}

private data class AddingDeckInfo(
    val id: Long,
    val title: String,
    /**
     * The word's SRS state in this deck for the practice type selected on the
     * Vocab tab (the same state the dashboard shows), or null when the deck does
     * not contain the word.
     */
    val srsStatus: SrsItemStatus?,
)

@Composable
private fun rememberDialogState(vocabCardData: VocabCardData): SaveWordDialogState {
    val repository = koinInject<VocabPracticeRepository>()
    val srsCardRepository = koinInject<SrsCardRepository>()
    val vocabSrsManager = koinInject<VocabSrsManager>()
    val appPreferences = koinInject<PreferencesContract.AppPreferences>()
    val coroutineScope = rememberCoroutineScope()
    return remember {
        SaveWordDialogState(
            vocabCardData = vocabCardData,
            repository = repository,
            srsCardRepository = srsCardRepository,
            vocabSrsManager = vocabSrsManager,
            appPreferences = appPreferences,
            coroutineScope = coroutineScope,
        )
    }
}

private class SaveWordDialogState(
    private val vocabCardData: VocabCardData,
    private val repository: VocabPracticeRepository,
    private val srsCardRepository: SrsCardRepository,
    private val vocabSrsManager: VocabSrsManager,
    private val appPreferences: PreferencesContract.AppPreferences,
    private val coroutineScope: CoroutineScope,
) {

    private val _state = mutableStateOf<AddingState>(AddingState.Loading)
    val state: State<AddingState> = _state

    /**
     * Whether the card is saved with its kanji expression. Defaults to on when the
     * word has a kanji form; when off, the card is saved with the kana reading only
     * (kanji_reading = null), for words that are usually written in kana.
     */
    val saveWithKanji = mutableStateOf(vocabCardData.kanjiReading != null)

    val canToggleKanji: Boolean = vocabCardData.kanjiReading != null

    val effectiveCardData: VocabCardData
        get() = if (saveWithKanji.value) {
            vocabCardData
        } else {
            vocabCardData.copy(kanjiReading = null)
        }

    init {
        coroutineScope.launch {
            // a deck "contains" the word when a card carries the same word id —
            // dictionary_word_id for dictionary words, manual_word_id for manually
            // added words (see getDeckIdsContainingWord)
            val decksContainingWord = decksContainingWord()
            // Same deck order as the Vocab dashboard (position, or last review date
            // depending on the sort preference) — getDecks() returns the decks sorted
            val orderIndex = vocabSrsManager.getDecks().decks
                .withIndex().associate { (index, deck) -> deck.id to index }
            _state.value = AddingState.SelectingDeck(
                decks = repository.getDecks()
                    .sortedBy { orderIndex[it.id] ?: Int.MAX_VALUE }
                    .map {
                        AddingDeckInfo(
                            id = it.id,
                            title = it.title,
                            srsStatus = decksContainingWord[it.id],
                        )
                    },
                selectedDeck = mutableStateOf(null),
            )
        }
    }

    /**
     * The decks that contain the word, mapped to its SRS state in each of them for
     * the practice type selected on the Vocab tab — the same state the dashboard shows.
     */
    private suspend fun decksContainingWord(): Map<Long, SrsItemStatus> {
        val practiceType = ScreenVocabPracticeType
            .from(appPreferences.vocabDashboardPracticeType.get())
            .dataType
        return repository
            .getDecksContainingEntry(
                kanji = effectiveCardData.kanjiReading,
                kana = effectiveCardData.kanaReading,
                dictionaryWordId = effectiveCardData.dictionaryWordId,
            )
            .associate { entry ->
                entry.deckId to vocabSrsManager.getSrsStatus(
                    srsCardRepository.get(practiceType.toSrsKey(entry.entryId)),
                )
            }
    }

    fun toggleKanji() {
        if (!canToggleKanji) return
        saveWithKanji.value = !saveWithKanji.value
        // The displayed form changed, so the "already contains" states are re-evaluated
        // for it. For dictionary words the result is the same either way (the word id
        // is the dictionary word id, independent of the displayed form); it matters
        // for manually added words, whose identity is the displayed form.
        coroutineScope.launch {
            val decksContainingWord = decksContainingWord()
            val current = _state.value
            if (current is AddingState.SelectingDeck) {
                _state.value = current.copy(
                    decks = current.decks.map {
                        it.copy(srsStatus = decksContainingWord[it.id])
                    },
                )
            }
        }
    }

    fun createNewDeck() {
        _state.value = AddingState.CreateNewDeck(
            title = mutableStateOf(""),
        )
    }

    fun save() {
        val currentState = _state.value
        coroutineScope.launch {
            var removed = false
            when (currentState) {
                is AddingState.CreateNewDeck -> {
                    _state.value = AddingState.Saving(removing = false)
                    repository.createDeck(
                        title = currentState.title.value,
                        words = listOf(effectiveCardData),
                    )
                }

                is AddingState.SelectingDeck -> {
                    val deckId = currentState.selectedDeck.value ?: return@launch
                    val selectedDeck = currentState.decks.firstOrNull { it.id == deckId } ?: return@launch
                    // Selecting a deck that already contains the word removes it from that deck
                    removed = selectedDeck.srsStatus != null
                    _state.value = AddingState.Saving(removing = removed)
                    if (removed) {
                        repository.deleteCardFromDeck(
                            deckId = deckId,
                            kanji = effectiveCardData.kanjiReading,
                            kana = effectiveCardData.kanaReading,
                            dictionaryWordId = effectiveCardData.dictionaryWordId,
                        )
                    } else {
                        repository.addCard(deckId, effectiveCardData)
                    }
                }

                else -> return@launch
            }
            _state.value = AddingState.Completed(removed = removed)
        }
    }
}

/**
 * The small colored dot marking a deck that already contains the word, tinted by
 * the word's SRS state there (blue = new, yellow = due, green = done).
 */
@Composable
private fun SrsStatusDot(status: SrsItemStatus) {
    val color: Color = when (status) {
        SrsItemStatus.New -> MaterialTheme.extraColorScheme.new
        SrsItemStatus.Review -> MaterialTheme.extraColorScheme.due
        SrsItemStatus.Done -> MaterialTheme.extraColorScheme.success
    }
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(color, CircleShape),
    )
}
