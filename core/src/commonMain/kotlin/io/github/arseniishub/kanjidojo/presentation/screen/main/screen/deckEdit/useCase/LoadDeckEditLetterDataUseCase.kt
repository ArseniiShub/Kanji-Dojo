package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase

import io.github.arseniishub.kanjidojo.core.appData.AppDataRepository
import io.github.arseniishub.kanjidojo.core.japanese.CharacterClassification
import io.github.arseniishub.kanjidojo.core.japanese.dakutenHiraganaReadings
import io.github.arseniishub.kanjidojo.core.japanese.hiraganaReadings
import io.github.arseniishub.kanjidojo.core.japanese.hiraganaToKatakana
import io.github.arseniishub.kanjidojo.core.userData.database.LetterPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditScreenConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

interface LoadDeckEditLetterDataUseCase {

    suspend operator fun invoke(configuration: DeckEditScreenConfiguration.LetterDeck): DeckEditLetterData
}

data class DeckEditLetterData(val title: String?, val characters: List<String>)

class DefaultLoadDeckEditLetterDataUseCase(
    private val letterPracticeRepository: LetterPracticeRepository,
    private val appDataRepository: AppDataRepository,
) : LoadDeckEditLetterDataUseCase {

    override suspend operator fun invoke(configuration: DeckEditScreenConfiguration.LetterDeck): DeckEditLetterData =
        withContext(Dispatchers.IO) {
            when (configuration) {
                is DeckEditScreenConfiguration.LetterDeck.CreateNew -> {
                    DeckEditLetterData(null, emptyList())
                }

                is DeckEditScreenConfiguration.LetterDeck.CreateDerived -> {
                    val characters = when (val classification = configuration.classification) {
                        CharacterClassification.Kana.Hiragana -> {
                            (hiraganaReadings.toList() + dakutenHiraganaReadings.toList()).map {
                                it.first.toString()
                            }
                        }

                        CharacterClassification.Kana.Katakana -> {
                            (hiraganaReadings.toList() + dakutenHiraganaReadings.toList()).map {
                                hiraganaToKatakana(it.first).toString()
                            }
                        }

                        else -> {
                            classification as CharacterClassification.DBDefined
                            appDataRepository.getKanjiForClassification(
                                classification = classification.dbValue,
                            )
                        }
                    }

                    DeckEditLetterData(
                        title = configuration.title,
                        characters = characters,
                    )
                }

                is DeckEditScreenConfiguration.LetterDeck.Edit -> {
                    val deck = letterPracticeRepository.getDeck(configuration.letterDeckId)
                    val characters =
                        letterPracticeRepository.getDeckCharacters(configuration.letterDeckId)
                    DeckEditLetterData(
                        title = deck.name,
                        characters = characters,
                    )
                }
            }
        }
}
