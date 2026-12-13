package ua.syt0r.kanji.core.user_data.database

import app.cash.sqldelight.db.SqlDriver
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import ua.syt0r.kanji.core.app_data.data.kanaToHiragana
import ua.syt0r.kanji.core.file.PlatformFile
import ua.syt0r.kanji.core.srs.LetterPracticeType
import ua.syt0r.kanji.core.user_data.db.UserDataDatabase
import kotlin.time.Duration


data class DatabaseConnection(
    val sqlDriver: SqlDriver,
    val database: UserDataDatabase
) {
    fun closeConnection() = sqlDriver.close()
}

sealed interface DatabaseMigrationState {
    data object Idle : DatabaseMigrationState

    data class Running(
        val message: String,
        val progress: Progress? = null
    ) : DatabaseMigrationState {
        data class Progress(val current: Int, val total: Int)
    }
}

class UserDatabaseInfo(
    val version: Long,
    val file: PlatformFile
)


data class LetterDeck(
    val id: Long,
    val name: String,
    val position: Int,
)

data class CharacterStudyProgress(
    val character: String,
    val practiceType: LetterPracticeType,
    val lastReviewTime: Instant,
    val repeats: Int,
    val lapses: Int,
)


data class VocabDeck(
    val id: Long,
    val title: String,
    val position: Int
)

/**
 * A deck entry of the word shown on the info screen: which deck it is in, under
 * what displayed form, and the entry id that its SRS state is keyed by.
 */
data class VocabDeckEntryInfo(
    val entryId: Long,
    val deckId: Long,
    val deckTitle: String,
    val kanji: String?,
    val kana: String
)

data class VocabCardData(
    val kanjiReading: String?,
    val kanaReading: String,
    val meaning: String?,
    val dictionaryId: Long?
)

/**
 * First id assigned to a manually added word (vocab_manual_word). Ids grow from here
 * so they can never collide with dictionary entry ids — vocab_deck_entry.word_key
 * carries either kind, and membership matching relies on the two ranges staying
 * disjoint. Dictionary entry ids currently top out around 9 million.
 */
const val MANUAL_WORD_ID_BASE = 500_000_000L

data class SavedVocabCard(
    val cardId: Long,
    val deckId: Long,
    val data: VocabCardData
)

/**
 * Matches a vocab search [query] against this card's readings, its stored meaning,
 * and — when provided — the bundled dictionary glosses of its word.
 *
 * [query] must be trimmed and kana-normalized with [kanaToHiragana] before
 * calling, so the stored readings can be normalized the same way and the two
 * scripts match interchangeably.
 *
 * Dictionary glosses are only consulted for queries of at least
 * [MIN_DICTIONARY_GLOSS_QUERY_LENGTH] characters: every word carries several
 * glosses, so shorter queries would match so much of the dictionary as to be
 * useless. Reading and stored-meaning matching is unaffected by the threshold.
 */
fun VocabCardData.matchesVocabQuery(
    query: String,
    dictionaryGlosses: List<String>? = null
): Boolean {
    return kanjiReading?.contains(query, ignoreCase = true) == true ||
        kanaReading.kanaToHiragana().contains(query, ignoreCase = true) ||
        meaning?.contains(query, ignoreCase = true) == true ||
        (query.length >= MIN_DICTIONARY_GLOSS_QUERY_LENGTH &&
            dictionaryGlosses?.any { it.contains(query, ignoreCase = true) } == true)
}

/**
 * Shortest query allowed to match dictionary glosses, see [matchesVocabQuery].
 * Public so callers that prefetch glosses can skip the lookup for shorter queries.
 */
const val MIN_DICTIONARY_GLOSS_QUERY_LENGTH = 2


data class ReviewHistoryItem(
    val key: String,
    val practiceType: Long,
    val timestamp: Instant,
    val duration: Duration,
    val grade: Int,
    val mistakes: Int,
    val deckId: Long,
)

data class ReviewHistoryStatItem(
    val key: String,
    val practiceTypeToDataMap: Map<Long, PracticeTypeData>
) {
    data class PracticeTypeData(val firstReview: Instant, val lastReview: Instant)
}

class StreakData(
    val start: LocalDate,
    val end: LocalDate,
    val length: Int
)

data class TextAnalysisData(
    val text: String,
    val timestamp: Instant,
    val translation: String,
    val annotatedTextJson: String
)