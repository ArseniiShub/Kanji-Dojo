package io.github.arseniishub.kanjidojo.core.userData.database

import io.github.arseniishub.kanjidojo.core.srs.SrsCardKey
import io.github.arseniishub.kanjidojo.core.srs.fsrs.FsrsCard
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Instant

interface ObservableRepository {
    val changesFlow: SharedFlow<Unit>
}

interface LetterPracticeRepository : ObservableRepository {
    suspend fun createDeck(title: String, characters: List<String>)
    suspend fun createDeckAndMerge(title: String, deckIdToMerge: List<Long>)
    suspend fun updateDeckPositions(deckIdToPositionMap: Map<Long, Int>)
    suspend fun deleteDeck(id: Long)
    suspend fun updateDeck(id: Long, title: String, charactersToAdd: List<String>, charactersToRemove: List<String>)

    suspend fun getDecks(): List<LetterDeck>
    suspend fun getDeck(id: Long): LetterDeck
    suspend fun getDeckCharacters(id: Long): List<String>
}

interface VocabDeckRepository : ObservableRepository {
    suspend fun createDeck(title: String, words: List<VocabCardData>)
    suspend fun mergeDecks(newDeckTitle: String, deckIdToMerge: List<Long>)
    suspend fun updateDeckPositions(deckIdToPositionMap: Map<Long, Int>)
    suspend fun deleteDeck(id: Long)
    suspend fun getDecks(): List<VocabDeck>

    /**
     * Deck entries keyed by the word's own id — dictionary cards match
     * [dictionaryWordId], manual cards match [manualWordId] — one row per entry
     * with its deck title. No text matching: the word is identified by the id it
     * carries, never by its displayed form.
     */
    suspend fun getDecksContainingEntry(dictionaryWordId: Long?, manualWordId: Long?): List<VocabDeckEntryInfo>

    suspend fun updateDeck(
        id: Long,
        title: String,
        cardsToAdd: List<VocabCardData>,
        cardsToUpdate: List<SavedVocabCard>,
        cardsToRemove: List<Long>,
    )
}

interface VocabCardRepository : ObservableRepository {
    suspend fun addCard(deckId: Long, data: VocabCardData)
    suspend fun updateCard(cardId: Long, data: VocabCardData)
    suspend fun deleteCard(id: Long)
    suspend fun deleteCardFromDeck(deckId: Long, dictionaryWordId: Long?, manualWordId: Long?)
    suspend fun getCardIdList(deckId: Long): List<Long>
    suspend fun getAllCards(): List<SavedVocabCard>
}

interface VocabPracticeRepository :
    VocabDeckRepository,
    VocabCardRepository

interface FsrsCardRepository : ObservableRepository {
    suspend fun get(key: SrsCardKey): FsrsCard?
    suspend fun getAll(): Map<SrsCardKey, FsrsCard>
    suspend fun update(key: SrsCardKey, card: FsrsCard)
}

interface ReviewHistoryRepository {
    suspend fun addReview(item: ReviewHistoryItem)
    suspend fun getReviews(start: Instant, end: Instant): List<ReviewHistoryItem>
    suspend fun getFirstReviewTime(key: String, practiceType: Long): Instant?
    suspend fun getDeckLastReview(deckId: Long, practiceTypes: List<Long>): Instant?
    suspend fun getTotalReviewsCount(): Long
    suspend fun getTotalReviewCount(key: String, practiceType: Long): Long
    suspend fun getUniqueReviewItemsCount(practiceTypes: List<Long>): Long
    suspend fun getTotalPracticeTime(singleReviewDurationLimit: Long): Duration
    suspend fun getStreaks(timeOffset: LocalTime): List<StreakData>
    suspend fun getReviewHistoryStatsForKeys(keys: List<String>): Map<String, ReviewHistoryStatItem>
}
