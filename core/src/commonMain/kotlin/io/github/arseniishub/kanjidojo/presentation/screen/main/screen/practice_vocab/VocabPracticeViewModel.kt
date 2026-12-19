package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import io.github.arseniishub.kanjidojo.core.VocabCardResolver
import io.github.arseniishub.kanjidojo.core.user_data.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_common.PracticeAnswer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_common.PracticeConfigurationCardsSelectorState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.VocabPracticeScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.MutableVocabReviewState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.SelectedReadingAnswer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeQueueState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeReviewState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocab_card.VocabCardEditResult

class VocabPracticeViewModel(
    private val viewModelScope: CoroutineScope,
    private val practicePreferences: PreferencesContract.PracticePreferences,
    private val getQueueDataUseCase: GetVocabPracticeQueueDataUseCase,
    private val practiceQueue: VocabPracticeQueue,
    private val vocabPracticeRepository: VocabPracticeRepository,
    private val vocabCardResolver: VocabCardResolver
) : VocabPracticeScreenContract.ViewModel {

    private lateinit var configuration: VocabPracticeScreenConfiguration

    private lateinit var _reviewState: MutableState<VocabPracticeQueueState.Review>
    private val _state = MutableStateFlow<ScreenState>(ScreenState.Loading)

    override val state: StateFlow<ScreenState>
        get() = _state

    override fun initialize(configuration: VocabPracticeScreenConfiguration) {
        if (this::configuration.isInitialized) return
        this.configuration = configuration

        viewModelScope.launch {

            val selectorState = PracticeConfigurationCardsSelectorState(
                cardsCount = configuration.cards.size,
                shuffle = mutableStateOf(practicePreferences.shuffle.get()),
                newCardsOrder = mutableStateOf(practicePreferences.newCardsOrder.get())
            )

            _state.value = ScreenState.Configuration(
                practiceType = configuration.practiceType,
                cardsSelectorState = selectorState,
                flashcard = VocabPracticeConfiguration.Flashcard(
                    translationInFront = mutableStateOf(
                        practicePreferences.vocabFlashcardMeaningInFront.get()
                    )
                ),
                readingPicker = VocabPracticeConfiguration.ReadingPicker(
                    showMeaning = mutableStateOf(
                        practicePreferences.vocabReadingPickerShowMeaning.get()
                    )
                ),
                writing = VocabPracticeConfiguration.Writing(
                    showKanaReading = mutableStateOf(
                        practicePreferences.vocabWritingShowKanaReading.get()
                    )
                )
            )
        }
    }

    override fun configure() {
        val configurationState = _state.value as? ScreenState.Configuration ?: return
        _state.value = ScreenState.Loading

        viewModelScope.launch {
            practicePreferences.apply {
                shuffle.set(configurationState.cardsSelectorState.shuffle.value)
                newCardsOrder.set(configurationState.cardsSelectorState.newCardsOrder.value)
                vocabReadingPickerShowMeaning.set(configurationState.readingPicker.showMeaning.value)
                vocabFlashcardMeaningInFront.set(configurationState.flashcard.translationInFront.value)
                vocabWritingShowKanaReading.set(configurationState.writing.showKanaReading.value)
            }

            practiceQueue.initialize(
                items = getQueueDataUseCase(configuration, configurationState)
            )

            practiceQueue.state
                .onEach { applyToScreenState(it) }
                .launchIn(viewModelScope)
        }
    }

    override fun revealFlashcard() {
        val currentState = _reviewState.value.state as MutableVocabReviewState.Flashcard
        currentState.showAnswer.value = true
    }

    override fun submitReadingPickerAnswer(answer: String) {
        val currentState = _reviewState.value.state as MutableVocabReviewState.Reading
        currentState.apply {
            displayReading.value = currentState.revealedReading
            selectedAnswer.value = SelectedReadingAnswer(answer, currentState.correctAnswer)
        }
    }

    override fun next(answer: PracticeAnswer) {
        viewModelScope.launch { practiceQueue.submitAnswer(answer) }
    }

    override fun finishPractice() {
        practiceQueue.immediateFinish()
    }

    override fun onVocabCardEditResult(result: VocabCardEditResult.CardEdit) {
        // The review state can be uninitialized (the screen was opened, but the
        // session never started) or already moved past the edited card — a stale
        // result must not corrupt another card.
        if (!this::_reviewState.isInitialized) return
        val reviewState = _reviewState.value.state.asImmutable
        if (reviewState.deckId != result.deckId || reviewState.savedCard.cardId != result.cardId)
            return

        viewModelScope.launch {
            vocabPracticeRepository.updateCard(result.cardId, result.cardData)
            // The flow-based reset of the card cache caused by the write above
            // is processed asynchronously — drop the cache synchronously so
            // the refresh re-resolves the card from the database.
            vocabCardResolver.invalidateCache()
            practiceQueue.refreshCurrentReviewState()
        }
    }

    private fun applyToScreenState(queueState: VocabPracticeQueueState) {
        when (queueState) {
            VocabPracticeQueueState.Loading -> {
                _state.value = ScreenState.Loading
            }

            is VocabPracticeQueueState.Review -> {
                if (::_reviewState.isInitialized.not()) {
                    _reviewState = mutableStateOf(queueState)
                } else {
                    _reviewState.value = queueState
                }

                if (_state.value !is ScreenState.Review) {
                    _state.value = ScreenState.Review(
                        state = derivedStateOf { _reviewState.value.toPracticeReviewState() }
                    )
                }
            }

            is VocabPracticeQueueState.Summary -> {
                _state.value = ScreenState.Summary(
                    practiceDuration = queueState.duration,
                    results = queueState.items
                )
            }
        }
    }

    private fun VocabPracticeQueueState.Review.toPracticeReviewState(): VocabPracticeReviewState {
        return VocabPracticeReviewState(
            progress = progress,
            reviewState = state.asImmutable,
            answers = answers
        )
    }

}