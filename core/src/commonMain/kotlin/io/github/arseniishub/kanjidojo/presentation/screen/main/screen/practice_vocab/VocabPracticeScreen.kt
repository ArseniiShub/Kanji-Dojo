package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocab_card.SuggestedVocabCardData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocab_card.VocabCardEditResult
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocab_card.VocabCardScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocab_card.VocabCardScreenMode

@Composable
fun VocabPracticeScreen(
    configuration: VocabPracticeScreenConfiguration,
    mainNavigationState: MainNavigationState,
    viewModel: VocabPracticeScreenContract.ViewModel = getMultiplatformViewModel()
) {

    LaunchedEffect(Unit) {
        viewModel.initialize(configuration)

        // Consumed on every re-entry (also from the info screen — a null no-op).
        // A non-CardEdit result left in the static storage is a stale one from
        // another screen and is discarded along with the consume.
        val result = VocabCardScreenContract.VocabCardResultStorage.consumeResult()
        if (result is VocabCardEditResult.CardEdit) {
            viewModel.onVocabCardEditResult(result)
        }
    }

    VocabPracticeScreenUI(
        state = viewModel.state.collectAsState(),
        onConfigured = { viewModel.configure() },
        onFlashcardAnswerRevealClick = { viewModel.revealFlashcard() },
        onReadingPickerAnswerSelected = { viewModel.submitReadingPickerAnswer(it) },
        onNext = { viewModel.next(it) },
        onEditClick = {
            mainNavigationState.navigate(
                MainDestination.VocabCard(
                    screenMode = VocabCardScreenMode.EditCard(
                        deckId = it.deckId,
                        cardId = it.savedCard.cardId
                    ),
                    cardData = SuggestedVocabCardData(
                        cardId = it.savedCard.cardId,
                        cardData = it.savedCard.data,
                        useDictionaryMeaningByDefault = true
                    )
                )
            )
        },
        onInfoClick = { mainNavigationState.navigate(MainDestination.Info(it.vocabReference)) },
        onSummaryItemClick = {mainNavigationState.navigate(MainDestination.Info(it.vocabReference))},
        navigateBack = { mainNavigationState.navigateBack() },
        finishPractice = { viewModel.finishPractice() }
    )

}