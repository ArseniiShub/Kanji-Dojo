package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase

import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.userData.database.LetterPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditItemAction
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.LetterDeckEditListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.VocabDeckEditListItem

interface SaveDeckUseCase {
    suspend operator fun invoke(
        configuration: DeckEditScreenConfiguration,
        title: String,
        list: List<DeckEditListItem>
    )
}

class DefaultSaveDeckUseCase(
    private val letterPracticeRepository: LetterPracticeRepository,
    private val vocabPracticeRepository: VocabPracticeRepository
) : SaveDeckUseCase {

    override suspend fun invoke(
        configuration: DeckEditScreenConfiguration,
        title: String,
        list: List<DeckEditListItem>
    ) {
        Logger.logMethod()
        when (configuration) {
            is DeckEditScreenConfiguration.LetterDeck.CreateNew,
            is DeckEditScreenConfiguration.LetterDeck.CreateDerived -> {
                letterPracticeRepository.createDeck(
                    title = title,
                    characters = list.filter<LetterDeckEditListItem>(DeckEditItemAction.Add)
                        .map { it.character },
                )
            }

            is DeckEditScreenConfiguration.LetterDeck.Edit -> {
                letterPracticeRepository.updateDeck(
                    id = configuration.letterDeckId,
                    title = title,
                    charactersToAdd = list.filter<LetterDeckEditListItem>(DeckEditItemAction.Add)
                        .map { it.character },
                    charactersToRemove = list.filter<LetterDeckEditListItem>(DeckEditItemAction.Remove)
                        .map { it.character }
                )
            }

            DeckEditScreenConfiguration.VocabDeck.CreateNew,
            is DeckEditScreenConfiguration.VocabDeck.CreateDerived -> {
                vocabPracticeRepository.createDeck(
                    title = title,
                    words = list.filter<VocabDeckEditListItem>(DeckEditItemAction.Add)
                        .map { it.resultCardData.value }
                )
            }

            is DeckEditScreenConfiguration.VocabDeck.Edit -> {
                vocabPracticeRepository.updateDeck(
                    id = configuration.vocabDeckId,
                    title = title,
                    cardsToAdd = list.filter<VocabDeckEditListItem>(DeckEditItemAction.Add)
                        .map { it.resultCardData.value },
                    cardsToUpdate = list.filter<VocabDeckEditListItem>(DeckEditItemAction.Nothing)
                        .mapNotNull {
                            it.savedVocabCard?.copy(
                                data = it.editResult.value?.cardData ?: return@mapNotNull null
                            )
                        },
                    cardsToRemove = list.filter<VocabDeckEditListItem>(DeckEditItemAction.Remove)
                        .mapNotNull { it.savedVocabCard?.cardId }
                )
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : DeckEditListItem> List<DeckEditListItem>.filter(
        action: DeckEditItemAction
    ): List<T> {
        return filter { it.action.value == action } as List<T>
    }

}