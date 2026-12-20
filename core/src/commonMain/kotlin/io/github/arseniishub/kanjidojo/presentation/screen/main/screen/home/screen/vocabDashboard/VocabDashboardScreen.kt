package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import io.github.arseniishub.kanjidojo.core.userData.database.VocabCardData
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.DeckPickerScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabPracticeScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.SuggestedVocabCardData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardEditResult
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardScreenMode

@Composable
fun VocabDashboardScreen(
    mainNavigationState: MainNavigationState,
    viewModel: VocabDashboardScreenContract.ViewModel = getMultiplatformViewModel(),
) {
    LaunchedEffect(Unit) {
        // Consumed on every re-entry (a null no-op): the word screen stores its
        // result in the static storage and the opener picks it up — the same
        // pattern as the practice screen. A non-CardEdit result left in the
        // static storage is a stale one from another screen and is discarded.
        val result = VocabCardScreenContract.VocabCardResultStorage.consumeResult()
        if (result is VocabCardEditResult.CardEdit) {
            viewModel.onVocabCardEditResult(result)
        }
    }

    VocabDashboardScreenUI(
        screenState = viewModel.screenState.collectAsState(),
        searchState = viewModel.searchState.collectAsState(),
        mergeDecks = { viewModel.mergeDecks(it) },
        sortDecks = { viewModel.sortDecks(it) },
        onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
        onSearchWordClick = { word ->
            val screenData = InfoScreenData.Vocab(
                id = word.dictionaryWordId,
                kanjiReading = word.kanjiReading,
                kanaReading = word.kanaReading,
                meaning = word.meaning,
                manualWordId = word.manualWordId,
            )
            mainNavigationState.navigate(MainDestination.Info(screenData))
        },
        onSearchDeckClick = { deckId ->
            val configuration = DeckDetailsScreenConfiguration.VocabDeck(deckId)
            mainNavigationState.navigate(MainDestination.DeckDetails(configuration))
        },
        onSearchWordEditClick = { deckId, word ->
            val destination = MainDestination.VocabCard(
                screenMode = VocabCardScreenMode.EditCard(
                    deckId = deckId,
                    cardId = word.cardId,
                ),
                cardData = SuggestedVocabCardData(
                    cardId = word.cardId,
                    cardData = VocabCardData(
                        kanjiReading = word.kanjiReading,
                        kanaReading = word.kanaReading,
                        meaning = word.meaning,
                        dictionaryWordId = word.dictionaryWordId,
                        manualWordId = word.manualWordId,
                    ),
                    useDictionaryMeaningByDefault = true,
                ),
            )
            mainNavigationState.navigate(destination)
        },
        onSearchWordRemoveClick = { word ->
            viewModel.removeSearchWord(word)
        },
        createDeck = {
            val destination = MainDestination.DeckPicker(DeckPickerScreenConfiguration.Vocab)
            mainNavigationState.navigate(destination)
        },
        navigateToDeckDetails = {
            val configuration = DeckDetailsScreenConfiguration.VocabDeck(it.deckId)
            mainNavigationState.navigate(MainDestination.DeckDetails(configuration))
        },
        navigateToDeckEdit = {
            val configuration = DeckEditScreenConfiguration.VocabDeck.Edit(it.title, it.deckId)
            mainNavigationState.navigate(MainDestination.DeckEdit(configuration))
        },
        startQuickPractice = { item, practiceType, words ->
            val configuration = VocabPracticeScreenConfiguration(
                cards = words.map { VocabPracticeScreenConfiguration.Card(it, item.deckId) },
                practiceType = practiceType,
            )
            mainNavigationState.navigate(MainDestination.VocabPractice(configuration))
        },
    )
}
