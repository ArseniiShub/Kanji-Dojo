package ua.syt0r.kanji.core.user_data.database.sqldelight

import ua.syt0r.kanji.core.srs.VocabPracticeType
import ua.syt0r.kanji.core.user_data.database.ObservableRepository
import ua.syt0r.kanji.core.user_data.database.ObservableUserDataRepository
import ua.syt0r.kanji.core.user_data.database.SavedVocabCard
import ua.syt0r.kanji.core.user_data.database.UserDataDatabaseContract
import ua.syt0r.kanji.core.user_data.database.VocabCardData
import ua.syt0r.kanji.core.user_data.database.VocabDeckEntryInfo
import ua.syt0r.kanji.core.user_data.database.VocabDeck
import ua.syt0r.kanji.core.user_data.database.VocabPracticeRepository
import ua.syt0r.kanji.core.user_data.db.UserDataQueries

class SqlDelightVocabPracticeRepository(
    observableRepository: ObservableUserDataRepository
) : VocabPracticeRepository,
    ObservableRepository by observableRepository,
    UserDataDatabaseContract.TransactionScope by observableRepository {

    constructor(
        databaseManager: UserDataDatabaseContract.Manager
    ) : this(ObservableUserDataRepository(databaseManager))

    override suspend fun createDeck(
        title: String,
        words: List<VocabCardData>
    ) = writeTransaction {
        insertVocabDeck(title)
        val deckId = getLastInsertRowId().executeAsOne()
        // Entries are displayed newest-first (id DESC), so insert the batch reversed to keep the added order
        words.asReversed().forEach { insert(deckId, it) }
    }


    override suspend fun mergeDecks(
        newDeckTitle: String,
        deckIdToMerge: List<Long>
    ) = writeTransaction {
        // Entries keep their ids, so the merged deck inherits the global newest-first (id DESC) order
        insertVocabDeck(title = newDeckTitle)
        val deckId = getLastInsertRowId().executeAsOne()
        migrateVocabDeckEntries(deckId, deckIdToMerge)
        migrateDeckForReviewHistory(
            deckId = deckId,
            deckIdToMigrate = deckIdToMerge,
            practiceTypes = VocabPracticeType.srsPracticeTypeValues
        )
        deckIdToMerge.forEach { deleteVocabDeck(it) }
    }

    override suspend fun updateDeckPositions(
        deckIdToPositionMap: Map<Long, Int>
    ) = writeTransaction {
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

    override suspend fun getDecksContainingWord(
        kanji: String?,
        kana: String,
        wordId: Long?
    ): List<Long> {
        return readTransaction {
            // same form / word-id matching as deleteCardFromDeck: the dialog relies on
            // both matching identically, or Remove would not delete what the hint said is contained
            getVocabDecksWithEntryLike(kanji = kanji ?: "", kana = kana, wordId = wordId).executeAsList()
        }
    }

    override suspend fun getDecksContainingEntry(
        kanji: String?,
        kana: String,
        wordId: Long?
    ): List<VocabDeckEntryInfo> {
        return readTransaction {
            getVocabDecksContainingEntry(kanji = kanji ?: "", kana = kana, wordId = wordId)
                .executeAsList()
                .map {
                    VocabDeckEntryInfo(
                        entryId = it.entry_id,
                        deckId = it.deck_id,
                        deckTitle = it.deck_title,
                        kanji = it.entry_kanji,
                        kana = it.entry_kana
                    )
                }
        }
    }

    override suspend fun updateDeck(
        id: Long,
        title: String,
        cardsToAdd: List<VocabCardData>,
        cardsToUpdate: List<SavedVocabCard>,
        cardsToRemove: List<Long>
    ) = writeTransaction {
        updateVocabDeckTitle(title, id)
        // New words land at the top of the deck (display is id DESC); insert the batch reversed to keep the added order
        cardsToAdd.asReversed().forEach { insert(id, it) }
        cardsToUpdate.forEach {
            updateVocabDeckEntry(
                it.data.kanjiReading,
                it.data.kanaReading,
                it.data.meaning,
                it.cardId
            )
        }
        cardsToRemove.forEach { deleteVocabDeckEntry(it) }
        deleteSrsStateForEntries(cardsToRemove)
    }

    override suspend fun addCard(
        deckId: Long,
        data: VocabCardData
    ): Unit = writeTransaction {
        // autoincrement ids put the new word at the top of the deck (display is id DESC)
        insert(deckId, data)
    }

    override suspend fun updateCard(
        cardId: Long,
        data: VocabCardData
    ): Unit = writeTransaction {
        updateVocabDeckEntry(data.kanjiReading, data.kanaReading, data.meaning, cardId)
    }

    override suspend fun deleteCard(id: Long) = writeTransaction {
        deleteVocabDeckEntry(id = id)
        deleteSrsStateForEntries(listOf(id))
    }

    override suspend fun deleteCardFromDeck(
        deckId: Long,
        kanji: String?,
        kana: String,
        wordId: Long?
    ) = writeTransaction {
        // fetch the ids first so the SRS state (keyed by entry id) can be removed with them
        val entryIds = getVocabDeckEntryIdsByWord(
            deckId = deckId, kanji = kanji ?: "", kana = kana, wordId = wordId
        ).executeAsList()
        // same form / word-id matching as getDecksContainingWord: the dialog relies on
        // both matching identically, or Remove would not delete what the hint said is contained
        deleteVocabDeckEntryByWord(deckId = deckId, kanji = kanji ?: "", kana = kana, wordId = wordId)
        deleteSrsStateForEntries(entryIds)
    }

    override suspend fun getCardIdList(
        deckId: Long
    ): List<Long> = readTransaction {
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
                    it.word_id
                )
            )
        }
    }

    private fun UserDataQueries.insert(
        deckId: Long,
        wordData: VocabCardData
    ) = wordData.apply {
        insertVocabDeckEntry(
            deckId,
            kanjiReading,
            kanaReading,
            meaning,
            dictionaryId
        )
    }

    // SRS state is keyed by the vocab entry id, so it is dead data once the entry is gone.
    // review_history is kept: the reviews still count toward the user's stats.
    private fun UserDataQueries.deleteSrsStateForEntries(entryIds: List<Long>) {
        if (entryIds.isNotEmpty()) {
            deleteFsrsCards(entryIds.map { it.toString() })
        }
    }

}

