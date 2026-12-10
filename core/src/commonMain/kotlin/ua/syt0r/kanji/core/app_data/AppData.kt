package ua.syt0r.kanji.core.app_data

import kotlinx.coroutines.Deferred
import kotlinx.serialization.Serializable
import ua.syt0r.kanji.BuildConfig
import ua.syt0r.kanji.core.app_data.data.CharacterRadical
import ua.syt0r.kanji.core.app_data.data.DetailedJapaneseWord
import ua.syt0r.kanji.core.app_data.data.FuriganaString
import ua.syt0r.kanji.core.app_data.data.JapaneseWord
import ua.syt0r.kanji.core.app_data.data.KanjiData
import ua.syt0r.kanji.core.app_data.data.RadicalData
import ua.syt0r.kanji.core.app_data.data.ReadingType
import ua.syt0r.kanji.core.app_data.data.VocabReading
import ua.syt0r.kanji.core.app_data.db.AppDataDatabase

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
     * [ua.syt0r.kanji.core.app_data.vocabFormKanjiPrefix]): for entries with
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
     * Curated difference notes for the word info screen's "Similar words"
     * section, in display order. Empty for words without curated notes.
     * [kanaReading] is the reading of the viewed word form; variant notes are
     * rendered with furigana resolved for it.
     */
    suspend fun getVocabSimilarWordNotes(
        entryId: Long,
        kanaReading: String
    ): List<VocabSimilarWordNote>

}

/**
 * One curated difference note from the word info screen's "Similar words"
 * section. A note either compares the word to another dictionary entry
 * ([word] != null, [variantForm] == null) or explains an alternative spelling
 * of the same entry ([variantForm] != null, [word] == null).
 */
data class VocabSimilarWordNote(
    val word: JapaneseWord?,
    val variantForm: String?,
    val note: String,
    /**
     * Usage examples, kept separate from [note] so the UI can render them as
     * their own styled line under the difference description. Null or blank
     * when the note has no examples.
     */
    val examples: String? = null,
    /**
     * Reading for the [variantForm] row: the viewed word's kana reading with
     * the furigana resolved for the variant's kanji form, so the spelling
     * shows its reading like the word header does. Null when the note is not
     * a variant note.
     */
    val variantReading: VocabReading? = null,
    /**
     * Glosses of the curated sense this row illustrates, joined with ", ".
     * Shown as the row's headline meaning instead of the entry's first
     * gloss. Null when no sense is curated for the row.
     */
    val senseGloss: String? = null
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