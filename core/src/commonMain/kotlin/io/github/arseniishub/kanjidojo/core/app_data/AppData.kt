package io.github.arseniishub.kanjidojo.core.app_data

import kotlinx.coroutines.Deferred
import kotlinx.serialization.Serializable
import io.github.arseniishub.kanjidojo.BuildConfig
import io.github.arseniishub.kanjidojo.core.app_data.data.CharacterRadical
import io.github.arseniishub.kanjidojo.core.app_data.data.DetailedJapaneseWord
import io.github.arseniishub.kanjidojo.core.app_data.data.FuriganaString
import io.github.arseniishub.kanjidojo.core.app_data.data.JapaneseWord
import io.github.arseniishub.kanjidojo.core.app_data.data.KanjiData
import io.github.arseniishub.kanjidojo.core.app_data.data.RadicalData
import io.github.arseniishub.kanjidojo.core.app_data.data.ReadingType
import io.github.arseniishub.kanjidojo.core.app_data.data.VocabReading
import io.github.arseniishub.kanjidojo.core.app_data.db.AppDataDatabase

const val AppDataDatabaseVersion: Long = BuildConfig.appDataDatabaseVersion.toLong()
const val AppDataDatabaseResourceName: String = BuildConfig.appDataAssetName

interface AppDataDatabaseProvider {
    fun provideAsync(): Deferred<AppDataDatabase>
}

interface AppDataRepository {

    suspend fun getStrokes(character: String): List<String>
    suspend fun getRadicalsInCharacter(character: String): List<CharacterRadical>

    suspend fun getMeanings(kanji: String): List<String>
    suspend fun getReadings(kanji: String): Map<String, ReadingType>
    suspend fun getClassificationsForKanji(kanji: String): List<String>
    suspend fun getKanjiForClassification(classification: String): List<String>
    suspend fun getCharacterReadingsOfLength(length: Int, limit: Int): List<String>
    suspend fun getData(kanji: String): KanjiData?

    suspend fun getRadicals(): List<RadicalData>
    suspend fun getCharactersWithRadicals(radicals: List<String>): List<String>
    suspend fun getAllRadicalsInCharactersWithSelectedRadicals(radicals: Set<String>): List<String>

    suspend fun getWordsWithTextCount(text: String): Int
    suspend fun getWordsWithText(
        text: String,
        offset: Int = 0,
        limit: Int = Int.MAX_VALUE
    ): List<JapaneseWord>

    suspend fun getWordExamples(letter: String): List<JapaneseWord>

    suspend fun getWord(id: Long, kanjiReading: String?, kanaReading: String): JapaneseWord?
    suspend fun findWords(
        id: Long?,
        kanjiReading: String?,
        kanaReading: String?
    ): List<JapaneseWord>

    suspend fun getKanaWordsWithTextCount(text: String): Int
    suspend fun getKanaWords(char: String, limit: Int, offset: Int): List<JapaneseWord>
    suspend fun getDetailedWord(id: Long): DetailedJapaneseWord?

    suspend fun getImportDeckWordsCount(classification: String): Int
    suspend fun getImportDeckWords(classification: String): List<ImportDeckWord>

    suspend fun getSentencesWithTextCount(text: String): Int
    suspend fun getSentencesWithText(
        text: String,
        offset: Int = 0,
        limit: Int = Int.MAX_VALUE
    ): List<Sentence>

    /**
     * Up to [limit] example sentences for a dictionary word, best first:
     * curated sense-example links, then lemma-indexed corpus sentences, then
     * surface substring matches — each tier excluding sentences a higher tier
     * already provides. An empty [surface] disables the surface tier.
     *
     * [formPrefix] is the leading ideograph run of [surface] (see
     * [io.github.arseniishub.kanjidojo.core.app_data.vocabFormKanjiPrefix]): for entries with
     * several kanji spellings, the curated and lemma tiers only serve
     * sentences that spell the word's own form. When nothing matches, the
     * implementation falls back to the entry-wide pool so variant spellings
     * the corpus never writes keep examples.
     */
    suspend fun getVocabExampleSentences(
        entryId: Long,
        surface: String,
        formPrefix: String,
        limit: Int
    ): List<Sentence>

    /**
     * Resolves a free-form reading to a dictionary entry — for manually added
     * words, which carry no stored word_id. Null when no entry matches.
     */
    suspend fun getVocabEntryIdForReading(reading: String): Long?

    suspend fun getWordSenses(idList: Set<Long>): List<VocabSenseGroup>

    /**
     * Glosses of every dictionary entry, keyed by entry id. The bundled dictionary
     * is immutable for the lifetime of the install, so implementations may cache
     * the result and hand out the same map on subsequent calls.
     */
    suspend fun getVocabGlosses(): Map<Long, List<String>>

    /**
     * Curated "Similar meanings" content for the word info screen: the groups
     * of words similar in sense to one sense of the viewed word. Empty for
     * words without curated content.
     *
     * Groups are the connected components of the curated sense-level
     * similarity graph (curation/similarity_data.sql, merged into the asset);
     * each sense of the viewed word touching an edge heads a group.
     */
    suspend fun getVocabSimilarWords(entryId: Long): VocabSimilarWords

    /**
     * Every dictionary entry sharing a kana reading with the viewed word —
     * the mechanical "Homophones" section. The viewed entry itself is
     * excluded; empty when no other entry shares the reading.
     */
    suspend fun getVocabWordsWithReading(reading: String, entryId: Long): List<JapaneseWord>

}

/**
 * Curated "Similar meanings" content for the word info screen: the groups of
 * similar words, each headed by one sense of the viewed word.
 */
data class VocabSimilarWords(
    val groups: List<VocabSimilarGroup>
)

/**
 * One group of words similar in meaning to one sense of the viewed word.
 * [senseGloss] and [description] head the group — the gloss of the viewed
 * word's sense and that sense's curated description — [examples] are the
 * group sense's own helper examples shown under the description, and
 * [members] are the other words the group illustrates.
 */
data class VocabSimilarGroup(
    val senseGloss: String?,
    val description: String?,
    val examples: String?,
    val members: List<VocabSimilarMember>
)

/**
 * One similar word in a group. [senseGloss] holds the glosses of the similar
 * word's sense the group illustrates, shown as the row headline; [description]
 * is that word's curated description for the sense, telling it apart from the
 * other group members; [examples] are example phrases in the group's context.
 */
data class VocabSimilarMember(
    val word: JapaneseWord,
    val senseGloss: String?,
    val description: String?,
    val examples: String?
)

data class ImportDeckWord(
    val id: Long,
    val kanji: String?,
    val kana: String,
    val meaning: String?
)

class VocabSenseGroup(
    val wordId: Long,
    val senseList: List<Sense>
) {

    data class Sense(
        val glossary: List<String>,
        val kanjiRestrictions: List<String>,
        val kanaRestrictions: List<String>
    )

    private fun getMatchingSense(kanjiReading: String?, kanaReading: String): Sense {
        return senseList.first {
            val kanjiCheck = kanjiReading == null ||
                    it.kanjiRestrictions.isEmpty() ||
                    it.kanjiRestrictions.contains(kanjiReading)
            val kanaCheck = it.kanaRestrictions.isEmpty() ||
                    it.kanaRestrictions.contains(kanaReading)
            kanjiCheck && kanaCheck
        }
    }

    fun getMatchingMeaning(kanjiReading: String?, kanaReading: String): String {
        return getMatchingSense(kanjiReading, kanaReading).glossary.joinToString()
    }

}

data class Sentence(
    val value: String,
    val translation: String,
    val furigana: FuriganaString
)

@Serializable
sealed interface WordClassification {

    val dbValue: String

    @Serializable
    data class JLPT(
        val level: Int
    ) : WordClassification {

        override val dbValue: String = "n$level"

        companion object {
            val all: List<JLPT> = (5 downTo 1).map { JLPT(it) }
        }
    }

    @Serializable
    data class Other(
        val index: Int
    ) : WordClassification {

        override val dbValue: String = "o$index"

        companion object {
            val all: List<Other> = (1..12).map { Other(it) }
        }
    }

}