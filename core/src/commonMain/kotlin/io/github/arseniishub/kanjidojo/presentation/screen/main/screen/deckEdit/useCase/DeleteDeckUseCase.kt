package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase

import io.github.arseniishub.kanjidojo.core.userData.database.LetterPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditScreenConfiguration

interface DeleteDeckUseCase {
    suspend operator fun invoke(configuration: DeckEditScreenConfiguration)
}

class DefaultDeleteDeckUseCase(
    private val letterPracticeRepository: LetterPracticeRepository,
    private val vocabPracticeRepository: VocabPracticeRepository,
) : DeleteDeckUseCase {

    override suspend fun invoke(configuration: DeckEditScreenConfiguration) {
        when (configuration) {
            is DeckEditScreenConfiguration.LetterDeck.Edit -> {
                letterPracticeRepository.deleteDeck(configuration.letterDeckId)
            }

            is DeckEditScreenConfiguration.VocabDeck.Edit -> {
                vocabPracticeRepository.deleteDeck(configuration.vocabDeckId)
            }

            else -> throw IllegalStateException("Trying to delete unsaved deck")
        }
    }
}
