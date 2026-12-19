package io.github.arseniishub.kanjidojo.core

import org.jetbrains.compose.resources.getString
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.core.app_data.AppDataRepository
import io.github.arseniishub.kanjidojo.core.app_data.data.FuriganaString
import io.github.arseniishub.kanjidojo.core.user_data.database.CachedUserDataState
import io.github.arseniishub.kanjidojo.core.user_data.database.SavedVocabCard
import io.github.arseniishub.kanjidojo.core.user_data.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenData
import io.github.arseniishub.kanjidojo.vocab_card_missing_meaning

data class ResolvedVocabCard(
    val dictionaryId: Long?,
    val kanjiReading: String?,
    val kanaReading: String,
    val furigana: FuriganaString?,
    val meaning: String,
    val pos: List<String>,
    val card: SavedVocabCard
)

data class ResolvedVocabDictionaryData(
    val furigana: FuriganaString?,
    val meaning: String?,
    val pos: List<String>?
)

fun ResolvedVocabCard.toInfoScreenData() =
    InfoScreenData.Vocab(dictionaryId, kanjiReading, kanaReading, meaning)

class VocabCardResolver(
    private val vocabPracticeRepository: VocabPracticeRepository,
    private val appDataRepository: AppDataRepository
) {

    val cardsCache = CachedUserDataState(
        resetFlow = vocabPracticeRepository.changesFlow,
        provider = { vocabPracticeRepository.getAllCards().associateBy { it.cardId } },
        debugTitle = "vocab_cards"
    )

    /**
     * Synchronously drops the cached cards. The [changesFlow]-based reset of
     * [cardsCache] is asynchronous, so after a card is written in this
     * process (e.g. a quick edit during practice) the caller invalidates the
     * cache this way before re-reading to avoid a stale read.
     */
    fun invalidateCache() {
        cardsCache.invalidate()
    }

    suspend fun getCard(cardId: Long): SavedVocabCard? {
        cardsCache.await()[cardId]?.let { return it }
        // The cache may be stale (a reset event was lost) — fall back to a fresh read.
        return vocabPracticeRepository.getAllCards().firstOrNull { it.cardId == cardId }
    }

    suspend fun resolveUserCard(cardId: Long): ResolvedVocabCard {
        val vocabCard = getCard(cardId)
            ?: error("Vocab card with id[$cardId] is not present in the user database")

        val kanjiReading = vocabCard.data.kanjiReading
        val kanaReading = vocabCard.data.kanaReading

        val dicData = vocabCard.data.dictionaryId
            ?.let { resolveDictionaryData(it, kanjiReading, kanaReading) }

        return ResolvedVocabCard(
            dictionaryId = vocabCard.data.dictionaryId,
            kanjiReading = kanjiReading,
            kanaReading = kanaReading,
            furigana = kanjiReading?.let { dicData?.furigana },
            meaning = vocabCard.data.meaning
                ?: dicData?.meaning
                ?: getString(Res.string.vocab_card_missing_meaning),
            pos = dicData?.pos ?: emptyList(),
            card = vocabCard
        )
    }

    private suspend fun resolveDictionaryData(
        jmDictId: Long,
        kanjiReading: String?,
        kanaReading: String
    ): ResolvedVocabDictionaryData {
        val word = appDataRepository.getWord(jmDictId, kanjiReading, kanaReading)
        if (word != null) {
            return ResolvedVocabDictionaryData(
                furigana = word.reading.furigana,
                meaning = word.combinedGlossary(),
                pos = word.partOfSpeechList
            )
        }

        val detailedWord = appDataRepository.getDetailedWord(jmDictId)
        if (detailedWord != null) {
            return ResolvedVocabDictionaryData(
                furigana = null,
                meaning = detailedWord.senseList.asSequence().flatMap { it.glossary }.firstOrNull(),
                pos = detailedWord.senseList.asSequence().flatMap { it.partOfSpeechList }.toList()
            )
        }

        return ResolvedVocabDictionaryData(
            furigana = null,
            meaning = null,
            pos = null
        )
    }

}