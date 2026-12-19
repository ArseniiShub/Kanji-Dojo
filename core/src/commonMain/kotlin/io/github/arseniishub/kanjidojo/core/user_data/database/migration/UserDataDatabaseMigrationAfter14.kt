package io.github.arseniishub.kanjidojo.core.user_data.database.migration

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import io.github.arseniishub.kanjidojo.core.user_data.database.MANUAL_WORD_ID_BASE
import io.github.arseniishub.kanjidojo.core.user_data.database.UserDataDatabaseContract

/**
 * Code half of the version 15 migration (see 14.sqm for the schema): registers every
 * distinct manually-added displayed form in vocab_manual_word — ids from the reserved
 * range — and keys the deck entries that share each form. Dictionary rows are keyed
 * in 14.sqm (word_key = word_id).
 */
object UserDataDatabaseMigrationAfter14 : UserDataDatabaseContract.Migration {

    override val version: Long = 14

    private data class ManualDeckEntry(
        val entryId: Long,
        val kanjiReading: String,
        val kanaReading: String
    )

    override suspend fun execute(driver: SqlDriver) {
        // Kanji NULL is normalized to '' to match the registry's unique key
        // (see vocab_manual_word in UserData.sq).
        val manualEntries = driver.executeQuery(
            identifier = null,
            sql = "SELECT id, IFNULL(kanji_reading, ''), kana_reading " +
                "FROM vocab_deck_entry WHERE word_id IS NULL AND word_key IS NULL;",
            mapper = {
                val list = mutableListOf<ManualDeckEntry>()
                while (it.next().value) {
                    list.add(
                        ManualDeckEntry(
                            entryId = it.getLong(0)!!,
                            kanjiReading = it.getString(1)!!,
                            kanaReading = it.getString(2)!!
                        )
                    )
                }
                QueryResult.Value(list)
            },
            parameters = 0
        ).value

        var nextManualWordId = MANUAL_WORD_ID_BASE
        manualEntries
            .groupBy { it.kanjiReading to it.kanaReading }
            .forEach { (form, entries) ->
                val (kanji, kana) = form
                driver.execute(
                    identifier = null,
                    sql = "INSERT INTO vocab_manual_word(id, kanji_reading, kana_reading) VALUES (?, ?, ?);",
                    parameters = 3
                ) {
                    bindLong(0, nextManualWordId)
                    bindString(1, kanji)
                    bindString(2, kana)
                }
                entries.forEach { entry ->
                    driver.execute(
                        identifier = null,
                        sql = "UPDATE vocab_deck_entry SET word_key = ? WHERE id = ?;",
                        parameters = 2
                    ) {
                        bindLong(0, nextManualWordId)
                        bindLong(1, entry.entryId)
                    }
                }
                nextManualWordId++
            }
    }

}
