package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.SuggestedVocabCardData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardScreenMode
import kotlinx.coroutines.flow.first

@Composable
fun DeckEditScreen(
    configuration: DeckEditScreenConfiguration,
    mainNavigationState: MainNavigationState,
    viewModel: DeckEditScreenContract.ViewModel = getMultiplatformViewModel(),
) {
    LaunchedEffect(Unit) {
        viewModel.initialize(configuration)

        val result = VocabCardScreenContract.VocabCardResultStorage.consumeResult()
        if (result != null) {
            // The result can outlive the deck edit screen: a double tap on the
            // word screen's confirm button pops this screen before the result
            // is consumed, leaving it pending in the static storage. The view
            // model state is only initialized after the async load completes,
            // so wait for it before applying the result (a direct call on a
            // fresh open used to crash with an uninitialized lateinit).
            viewModel.state.first { it is DeckEditScreenContract.ScreenState.Loaded }
            viewModel.notifyVocabCardResult(result)
        }
    }

    DeckEditScreenUI(
        configuration = configuration,
        state = viewModel.state.collectAsState(),
        navigateBack = { mainNavigationState.navigateBack() },
        submitSearch = { viewModel.searchCharacters(it) },
        dismissSearchResult = { viewModel.dismissSearchResult() },
        onItemClick = {
            val screenData = when (it) {
                is LetterDeckEditListItem -> InfoScreenData.Letter(it.character)

                is VocabDeckEditListItem -> {
                    val cardData = it.resultCardData.value
                    InfoScreenData.Vocab(
                        id = cardData.dictionaryWordId,
                        kanjiReading = cardData.kanjiReading,
                        kanaReading = cardData.kanaReading,
                        meaning = cardData.meaning,
                        manualWordId = cardData.manualWordId,
                    )
                }
            }
            mainNavigationState.navigate(MainDestination.Info(screenData))
        },
        toggleRemoval = { viewModel.toggleRemoval(it) },
        editItem = {
            val destination = MainDestination.VocabCard(
                screenMode = VocabCardScreenMode.Edit(it.index),
                cardData = SuggestedVocabCardData(
                    cardId = it.savedVocabCard?.cardId,
                    cardData = it.resultCardData.value,
                    useDictionaryMeaningByDefault = true,
                ),
            )
            mainNavigationState.navigate(destination)
        },
        saveChanges = { viewModel.saveDeck() },
        deleteDeck = { viewModel.deleteDeck() },
        addNewVocabCardClick = {
            val destination = MainDestination.VocabCard(
                screenMode = VocabCardScreenMode.New,
                cardData = SuggestedVocabCardData(),
            )
            mainNavigationState.navigate(destination)
        },
        onCompleted = {
            when {
                configuration is DeckEditScreenConfiguration.EditExisting && !it.wasDeleted -> {
                    mainNavigationState.navigateBack()
                }

                else -> mainNavigationState.popUpToHome()
            }
        },
    )
}
