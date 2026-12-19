package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase

import io.github.arseniishub.kanjidojo.core.VocabCardResolver
import io.github.arseniishub.kanjidojo.core.appData.AppDataRepository
import io.github.arseniishub.kanjidojo.core.appData.data.FuriganaString
import io.github.arseniishub.kanjidojo.core.appData.data.buildFuriganaString
import io.github.arseniishub.kanjidojo.core.appData.data.formattedVocabReading
import io.github.arseniishub.kanjidojo.core.appData.data.toFurigana
import io.github.arseniishub.kanjidojo.core.appData.data.withEncodedText
import io.github.arseniishub.kanjidojo.core.toInfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabPracticeItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabPracticeQueueItemDescriptor

interface GetVocabPracticeReadingDataUseCase {
    suspend operator fun invoke(
        descriptor: VocabPracticeQueueItemDescriptor.ReadingPicker,
    ): VocabPracticeItemData.Reading
}

class DefaultGetVocabPracticeReadingDataUseCase(
    private val vocabCardResolver: VocabCardResolver,
    private val appDataRepository: AppDataRepository,
) : GetVocabPracticeReadingDataUseCase {

    override suspend fun invoke(
        descriptor: VocabPracticeQueueItemDescriptor.ReadingPicker,
    ): VocabPracticeItemData.Reading {
        val card = vocabCardResolver.resolveUserCard(descriptor.cardId)

        val revealedReading: FuriganaString
        val hiddenReading: FuriganaString

        val question: String
        val correctAnswer: String

        var forceShowMeaning = false

        when {
            card.furigana != null -> {
                revealedReading = card.furigana
                val testCompound = revealedReading.compounds
                    .filter { it.annotation != null }
                    .random()
                question = testCompound.text
                correctAnswer = testCompound.annotation!!
                hiddenReading = revealedReading.withEncodedText(correctAnswer)
            }

            card.kanjiReading != null -> {
                revealedReading = formattedVocabReading(card.kanaReading, card.kanjiReading)
                hiddenReading = buildFuriganaString { append(card.kanjiReading) }
                question = card.kanaReading
                correctAnswer = card.kanaReading
            }

            else -> {
                val letter = card.kanaReading.random().toString()
                question = letter
                correctAnswer = letter
                revealedReading = card.kanaReading.toFurigana()
                hiddenReading = revealedReading.withEncodedText(letter)
                forceShowMeaning = card.kanaReading.length == 1
            }
        }

        val answers = listOf(correctAnswer)
            .plus(getSimilarKanjiReadings(correctAnswer))
            .distinct()
            .take(ANSWERS_COUNT)
            .shuffled()

        return VocabPracticeItemData.Reading(
            question = question,
            revealedReading = revealedReading,
            hiddenReading = hiddenReading,
            meaning = card.meaning,
            answers = answers,
            correctAnswer = correctAnswer,
            showMeaning = descriptor.showMeaning || forceShowMeaning,
            vocabReference = card.toInfoScreenData(),
            savedCard = card.card,
        )
    }

    private suspend fun getSimilarKanjiReadings(text: String): List<String> {
        val readings = mutableListOf<String>()
        readings.addAll(
            appDataRepository.getCharacterReadingsOfLength(text.length, ANSWERS_COUNT),
        )
        if (text.length > 1) {
            readings.addAll(
                appDataRepository.getCharacterReadingsOfLength(text.length - 1, ANSWERS_COUNT),
            )
        }
        return readings.shuffled()
    }

    companion object {
        private const val ANSWERS_COUNT = 8
    }
}
