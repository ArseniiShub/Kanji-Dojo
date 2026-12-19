package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab

import androidx.compose.runtime.State
import kotlinx.coroutines.flow.StateFlow
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_common.PracticeAnswer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_common.PracticeConfigurationCardsSelectorState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeReviewState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabSummaryItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocab_card.VocabCardEditResult
import kotlin.time.Duration

interface VocabPracticeScreenContract {

    interface ViewModel {
        val state: StateFlow<ScreenState>

        fun initialize(configuration: VocabPracticeScreenConfiguration)
        fun configure()

        fun revealFlashcard()
        fun submitReadingPickerAnswer(answer: String)
        fun next(answer: PracticeAnswer)
        fun finishPractice()
        fun onVocabCardEditResult(result: VocabCardEditResult.CardEdit)

    }

    sealed interface ScreenState {

        object Loading : ScreenState

        data class Configuration(
            val practiceType: ScreenVocabPracticeType,
            val cardsSelectorState: PracticeConfigurationCardsSelectorState,
            val flashcard: VocabPracticeConfiguration.Flashcard,
            val readingPicker: VocabPracticeConfiguration.ReadingPicker,
            val writing: VocabPracticeConfiguration.Writing
        ) : ScreenState

        data class Review(
            val state: State<VocabPracticeReviewState>
        ) : ScreenState

        data class Summary(
            val practiceDuration: Duration,
            val results: List<VocabSummaryItem>
        ) : ScreenState

    }

}