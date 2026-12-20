package io.github.arseniishub.kanjidojo.core.userData.database.sqldelight

import io.github.arseniishub.kanjidojo.core.srs.VocabPracticeType
import io.github.arseniishub.kanjidojo.core.userData.database.MANUAL_WORD_ID_BASE
import io.github.arseniishub.kanjidojo.core.userData.database.ObservableRepository
import io.github.arseniishub.kanjidojo.core.userData.database.ObservableUserDataRepository
import io.github.arseniishub.kanjidojo.core.userData.database.SavedVocabCard
import io.github.arseniishub.kanjidojo.core.userData.database.UserDataDatabaseContract
import io.github.arseniishub.kanjidojo.core.userData.database.VocabCardData
import io.github.arseniishub.kanjidojo.core.userData.database.VocabDeck
import io.github.arseniishub.kanjidojo.core.userData.database.VocabDeckEntryInfo
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.db.UserDataQueries

class SqlDelightVocabPracticeRepository(observableRepository: ObservableUserDataRepository) :
    VocabPracticeRepository,
    ObservableRepository by observableRepository,
    UserDataDatabaseContract.TransactionScope by observableRepository {

    constructor(
        databaseManager: UserDataDatabaseContract.Manager,
    ) : this(ObservableUserDataRepository(databaseManager))

    override suspend fun createDeck(title: String, words: List<VocabCardData>) = writeTransaction {
        insertVocabDeck(title)
        val deckId = getLastInsertRowId().executeAsOne()
        // Entries are displayed newest-first (id DESC), so insert the batch reversed to keep the added order
        words.asReversed().forEach { insert(deckId, it) }
    }

    override suspend fun mergeDecks(newDeckTitle: String, deckIdToMerge: List<Long>) = writeTransaction {
        // Entries keep their ids, so the merged deck inherits the global newest-first (id DESC) order
        insertVocabDeck(title = newDeckTitle)
        val deckId = getLastInsertRowId().executeAsOne()
        migrateVocabDeckEntries(deckId, deckIdToMerge)
        migrateDeckForReviewHistory(
            deckId = deckId,
            deckIdToMigrate = deckIdToMerge,
            practiceTypes = VocabPracticeType.srsPracticeTypeValues,
        )
        deckIdToMerge.forEach { deleteVocabDeck(it) }
    }

    override suspend fun updateDeckPositions(deckIdToPositionMap: Map<Long, Int>) = writeTransaction {
        deckIdToPositionMap.forEach { (deckId, position) ->
            updateVocabDeckPosition(position.toLong(), deckId)
        }
    }

    override suspend fun deleteDeck(id: Long) = writeTransaction {
        val entryIds = getVocabDeckEntryIds(id).executeAsList()
        deleteVocabDeck(id)
        deleteSrsStateForEntries(entryIds)
    }

    override suspend fun getDecks(): List<VocabDeck> = readTransaction {
        getVocabDecks().executeAsList().map { VocabDeck(it.id, it.title, it.position.toInt()) }
    }

    override suspend fun getDecksContainingWord(kanji: String?, kana: String, dictionaryWordId: Long?): List<Long> {
        return readTransaction {
            // same word id resolution as deleteCardFromDeck: the dialog relies on
            // both matching identically, or Remove would not delete what the hint said is contained
            val (wordDictionaryId, wordManualId) = resolveWordIds(kanji, kana, dictionaryWordId)
            if (wordDictionaryId == null && wordManualId == null) return@readTransaction emptyList()
            getDeckIdsContainingWord(wordDictionaryId, wordManualId).executeAsList()
        }
    }

    override suspend fun getDecksContainingEntry(
        kanji: String?,
        kana: String,
        dictionaryWordId: Long?,
    ): List<VocabDeckEntryInfo> {
        return readTransaction {
            val (wordDictionaryId, wordManualId) = resolveWordIds(kanji, kana, dictionaryWordId)
            if (wordDictionaryId == null && wordManualId == null) return@readTransaction emptyList()
            getVocabDecksContainingEntry(wordDictionaryId, wordManualId)
                .executeAsList()
                .map {
                    VocabDeckEntryInfo(
                        entryId = it.entry_id,
                        deckId = it.deck_id,
                        deckTitle = it.deck_title,
                        kanji = it.entry_kanji,
                        kana = it.entry_kana,
                    )
                }
        }
    }

    override suspend fun updateDeck(
        id: Long,
        title: String,
        cardsToAdd: List<VocabCardData>,
        cardsToUpdate: List<SavedVocabCard>,
        cardsToRemove: List<Long>,
    ) = writeTransaction {
        updateVocabDeckTitle(title, id)
        // New words land at the top of the deck (display is id DESC); insert the batch reversed to keep the added order
        cardsToAdd.asReversed().forEach { insert(id, it) }
        cardsToUpdate.forEach {
            updateEntry(it.cardId, it.data)
        }
        cardsToRemove.forEach { deleteVocabDeckEntry(it) }
        deleteSrsStateForEntries(cardsToRemove)
    }

    override suspend fun addCard(deckId: Long, data: VocabCardData): Unit = writeTransaction {
        // autoincrement ids put the new word at the top of the deck (display is id DESC)
        insert(deckId, data)
    }

    override suspend fun updateCard(cardId: Long, data: VocabCardData): Unit = writeTransaction {
        updateEntry(cardId, data)
    }

    override suspend fun deleteCard(id: Long) = writeTransaction {
        deleteVocabDeckEntry(id = id)
        deleteSrsStateForEntries(listOf(id))
    }

    override suspend fun deleteCardFromDeck(deckId: Long, kanji: String?, kana: String, dictionaryWordId: Long?) =
        writeTransaction {
            val (wordDictionaryId, wordManualId) = resolveWordIds(kanji, kana, dictionaryWordId)
            // same word id resolution as getDecksContainingWord: the dialog relies on
            // both matching identically, or Remove would not delete what the hint said is contained
            if (wordDictionaryId != null || wordManualId != null) {
                // fetch the ids first so the SRS state (keyed by entry id) can be removed with them
                val entryIds = getVocabDeckEntryIdsByWord(deckId, wordDictionaryId, wordManualId).executeAsList()
                deleteVocabDeckEntryByWord(deckId, wordDictionaryId, wordManualId)
                deleteSrsStateForEntries(entryIds)
            }
        }

    override suspend fun getCardIdList(deckId: Long): List<Long> = readTransaction {
        getVocabDeckEntryIds(deckId).executeAsList()
    }

    override suspend fun getAllCards(): List<SavedVocabCard> = readTransaction {
        getVocabDeckEntries().executeAsList().map {
            SavedVocabCard(
                cardId = it.id,
                deckId = it.deck_id,
                data = VocabCardData(
                    it.kanji_reading,
                    it.kana_reading,
                    it.meaning,
                    it.dictionary_word_id,
                ),
            )
        }
    }

    private fun UserDataQueries.insert(deckId: Long, wordData: VocabCardData) = wordData.run {
        val manualWordId = if (dictionaryWordId == null) {
            ensureManualWordId(kanjiReading, kanaReading, meaning)
        } else {
            null
        }
        insertVocabDeckEntry(
            deckId,
            kanjiReading,
            kanaReading,
            meaning,
            dictionaryWordId,
            manualWordId,
        )
    }

    // A manual card's identity follows its displayed form: an edit that changes the
    // text re-keys the entry to the manual word of its new form. Dictionary cards
    // keep their dictionary_word_id across edits.
    private fun UserDataQueries.updateEntry(cardId: Long, data: VocabCardData) {
        if (data.dictionaryWordId != null) {
            updateVocabDeckEntry(data.kanjiReading, data.kanaReading, data.meaning, cardId)
        } else {
            val manualWordId = ensureManualWordId(data.kanjiReading, data.kanaReading, data.meaning)
            updateVocabDeckEntryWithManualWordId(
                data.kanjiReading,
                data.kanaReading,
                data.meaning,
                manualWordId,
                cardId,
            )
        }
    }

    // Word identity for matching: dictionary words are identified by their dictionary
    // word id; manual words by their displayed form through the manual word registry
    // (manual_word_id). Exactly one side of the result is non-null — null on both
    // means the word has no identity yet (a manual word never registered), so it is
    // in no deck and matches nothing.
    private fun UserDataQueries.resolveWordIds(
        kanji: String?,
        kana: String,
        dictionaryWordId: Long?,
    ): Pair<Long?, Long?> = if (dictionaryWordId != null) {
        dictionaryWordId to null
    } else {
        null to getManualWordId(kanji ?: "", kana).executeAsOneOrNull()
    }

    // Registers the manual word if its displayed form is not registered yet and
    // returns its id (reserved range, see MANUAL_WORD_ID_BASE). Used on the add and
    // edit paths, where the manual word must exist before its deck entry is keyed.
    private fun UserDataQueries.ensureManualWordId(kanji: String?, kana: String, meaning: String?): Long {
        insertManualWord(
            firstId = MANUAL_WORD_ID_BASE,
            kanji = kanji ?: "",
            kana = kana,
            meaning = meaning,
        )
        return getManualWordId(kanji ?: "", kana).executeAsOne()
    }

    // SRS state is keyed by the vocab entry id, so it is dead data once the entry is gone.
    // review_history is kept: the reviews still count toward the user's stats.
    private fun UserDataQueries.deleteSrsStateForEntries(entryIds: List<Long>) {
        if (entryIds.isNotEmpty()) {
            deleteFsrsCards(entryIds.map { it.toString() })
        }
    }
}
