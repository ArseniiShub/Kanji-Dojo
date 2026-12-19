package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase

import io.github.arseniishub.kanjidojo.core.srs.SrsCardRepository
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesNewCardsOrder
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.VocabPracticeScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabPracticeCardConfigurationData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabPracticeQueueItemDescriptor
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabPracticeScreenConfiguration

interface GetVocabPracticeQueueDataUseCase {
    suspend operator fun invoke(
        configuration: VocabPracticeScreenConfiguration,
        configuratedState: ScreenState.Configuration
    ): List<VocabPracticeQueueItemDescriptor>
}

class DefaultGetVocabPracticeQueueDataUseCase(
    private val srsCardRepository: SrsCardRepository
) : GetVocabPracticeQueueDataUseCase {

    override suspend fun invoke(
        configuration: VocabPracticeScreenConfiguration,
        configuratedState: ScreenState.Configuration
    ): List<VocabPracticeQueueItemDescriptor> {
        return configuration.cards
            .let {
                val srsCardCache = srsCardRepository.getAll()
                val defaultCardsOrder = configuration.cards.map {
                    val srsKey = configuration.practiceType.dataType.toSrsKey(it.cardId)
                    VocabPracticeCardConfigurationData(
                        cardId = it.cardId,
                        deckId = it.deckId,
                        srsCardKey = srsKey,
                        isNew = srsCardCache.contains(srsKey).not()
                    )
                }

                val newCards = defaultCardsOrder.filter { it.isNew }
                val nonNewCards = defaultCardsOrder.filterNot { it.isNew }

                val selectorState = configuratedState.cardsSelectorState
                val shuffle = selectorState.shuffle.value
                val newCardsOrder = selectorState.newCardsOrder.value

                fun <T> List<T>.withShuffleApplied(): List<T> =
                    if (shuffle) shuffled() else this

                when (newCardsOrder) {
                    PreferencesNewCardsOrder.First -> newCards.withShuffleApplied()
                        .plus(nonNewCards.withShuffleApplied())

                    PreferencesNewCardsOrder.Last -> nonNewCards.withShuffleApplied()
                        .plus(newCards.withShuffleApplied())

                    PreferencesNewCardsOrder.Mixed -> defaultCardsOrder.withShuffleApplied()
                }
            }
            .take(configuratedState.cardsSelectorState.selectedCountIntState.value)
            .asSequence()
            .map { (wordId, deckId) ->
                when (configuratedState.practiceType) {
                    ScreenVocabPracticeType.Flashcard -> {
                        VocabPracticeQueueItemDescriptor.Flashcard(
                            cardId = wordId,
                            deckId = deckId,
                            translationInFont = configuratedState.flashcard.translationInFront.value
                        )
                    }

                    ScreenVocabPracticeType.ReadingPicker -> {
                        VocabPracticeQueueItemDescriptor.ReadingPicker(
                            cardId = wordId,
                            deckId = deckId,
                            showMeaning = configuratedState.readingPicker.showMeaning.value
                        )
                    }

                    ScreenVocabPracticeType.Writing -> {
                        VocabPracticeQueueItemDescriptor.Writing(
                            cardId = wordId,
                            deckId = deckId,
                            showKanaReading = configuratedState.writing.showKanaReading.value
                        )
                    }
                }
            }
            .toList()
    }

}