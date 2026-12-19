package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case

import io.github.arseniishub.kanjidojo.core.VocabCardResolver
import io.github.arseniishub.kanjidojo.core.app_data.AppDataRepository
import io.github.arseniishub.kanjidojo.core.app_data.loadVocabExampleSentences
import io.github.arseniishub.kanjidojo.core.app_data.data.formattedVocabReading
import io.github.arseniishub.kanjidojo.core.app_data.data.toFurigana
import io.github.arseniishub.kanjidojo.core.app_data.data.withEmptyFurigana
import io.github.arseniishub.kanjidojo.core.toInfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabExampleSentence
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeQueueItemDescriptor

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