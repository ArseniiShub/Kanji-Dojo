package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.DeckDetailsScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenData

@Composable
fun DeckDetailsScreen(
    configuration: DeckDetailsScreenConfiguration,
    mainNavigationState: MainNavigationState,
    viewModel: DeckDetailsScreenContract.ViewModel = getMultiplatformViewModel(),
) {
    LaunchedEffect(Unit) {
        viewModel.loadData(configuration)
    }

    DeckDetailsScreenUI(
        state = viewModel.state.collectAsState(),
        navigateUp = { mainNavigationState.navigateBack() },
        navigateToDeckEdit = {
            val deckEditConfiguration = when (configuration) {
                is DeckDetailsScreenConfiguration.LetterDeck -> {
                    DeckEditScreenConfiguration.LetterDeck.Edit(
                        title = viewModel.state.value.let { it as ScreenState.Loaded }.title,
                        letterDeckId = configuration.deckId,
                    )
                }

                is DeckDetailsScreenConfiguration.VocabDeck -> {
                    DeckEditScreenConfiguration.VocabDeck.Edit(
                        title = viewModel.state.value.let { it as ScreenState.Loaded }.title,
                        vocabDeckId = configuration.deckId,
                    )
                }
            }
            mainNavigationState.navigate(MainDestination.DeckEdit(deckEditConfiguration))
        },
        navigateToCharacterDetails = {
            val screenData = InfoScreenData.Letter(it)
            mainNavigationState.navigate(MainDestination.Info(screenData))
        },
        navigateToCardDetails = {
            val screenData = it.data.card.data
                .run { InfoScreenData.Vocab(dictionaryWordId, kanjiReading, kanaReading, meaning, manualWordId) }
            mainNavigationState.navigate(MainDestination.Info(screenData))
        },
        startGroupReview = { group ->
            val reviewConfiguration = viewModel.getPracticeConfiguration(group)
            mainNavigationState.navigate(reviewConfiguration)
        },
        startMultiselectReview = {
            val reviewConfiguration = viewModel.getMultiselectPracticeConfiguration()
            mainNavigationState.navigate(reviewConfiguration)
        },
    )
}
