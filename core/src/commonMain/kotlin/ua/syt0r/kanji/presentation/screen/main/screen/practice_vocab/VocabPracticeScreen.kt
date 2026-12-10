package ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import ua.syt0r.kanji.presentation.getMultiplatformViewModel
import ua.syt0r.kanji.presentation.screen.main.MainDestination
import ua.syt0r.kanji.presentation.screen.main.MainNavigationState
import ua.syt0r.kanji.presentation.screen.main.screen.feedback.FeedbackScreen
import ua.syt0r.kanji.presentation.screen.main.screen.feedback.FeedbackTopic
import ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab.data.VocabPracticeScreenConfiguration
import ua.syt0r.kanji.presentation.screen.main.screen.vocab_card.SuggestedVocabCardData
import ua.syt0r.kanji.presentation.screen.main.screen.vocab_card.VocabCardEditResult
import ua.syt0r.kanji.presentation.screen.main.screen.vocab_card.VocabCardScreenContract
import ua.syt0r.kanji.presentation.screen.main.screen.vocab_card.VocabCardScreenMode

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
        onFeedback = {
            mainNavigationState.navigate(
                MainDestination.Feedback(
                    FeedbackTopic.Expression(it.id, FeedbackScreen.VocabPractice)
                )
            )
        },
        navigateBack = { mainNavigationState.navigateBack() },
        finishPractice = { viewModel.finishPractice() }
    )

}