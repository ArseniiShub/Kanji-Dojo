package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase

import io.github.arseniishub.kanjidojo.core.VocabCardResolver
import io.github.arseniishub.kanjidojo.core.appData.AppDataRepository
import io.github.arseniishub.kanjidojo.core.appData.loadVocabExampleSentences
import io.github.arseniishub.kanjidojo.core.appData.data.formattedVocabReading
import io.github.arseniishub.kanjidojo.core.appData.data.toFurigana
import io.github.arseniishub.kanjidojo.core.appData.data.withEmptyFurigana
import io.github.arseniishub.kanjidojo.core.toInfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabExampleSentence
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabPracticeItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabPracticeQueueItemDescriptor

interface GetVocabPracticeFlashcardDataUseCase {
    suspend operator fun invoke(
        descriptor: VocabPracticeQueueItemDescriptor.Flashcard
    ): VocabPracticeItemData.Flashcard
}

class DefaultGetVocabPracticeFlashcardDataUseCase(
    private val vocabCardResolver: VocabCardResolver,
    private val appDataRepository: AppDataRepository
) : GetVocabPracticeFlashcardDataUseCase {

    override suspend fun invoke(
        descriptor: VocabPracticeQueueItemDescriptor.Flashcard
    ): VocabPracticeItemData.Flashcard {
        val card = vocabCardResolver.resolveUserCard(descriptor.cardId)
        val revealedReading = card.run {
            formattedVocabReading(kanaReading, kanjiReading, furigana)
        }
        val hiddenReading = card.furigana?.withEmptyFurigana()
            ?: card.kanjiReading?.toFurigana()
            ?: card.kanaReading.toFurigana()

        val sentence = appDataRepository.loadVocabExampleSentences(
            dictionaryId = card.dictionaryId,
            surface = card.kanjiReading ?: card.kanaReading,
            limit = 1
        ).firstOrNull()

        return VocabPracticeItemData.Flashcard(
            reading = revealedReading,
            hiddenReading = hiddenReading,
            meaning = card.meaning,
            exampleSentence = sentence?.let {
                VocabExampleSentence(
                    text = it.value,
                    it.furigana,
                    translation = it.translation
                )
            },
            showMeaningInFront = descriptor.translationInFont,
            vocabReference = card.toInfoScreenData(),
            savedCard = card.card
        )
    }

}