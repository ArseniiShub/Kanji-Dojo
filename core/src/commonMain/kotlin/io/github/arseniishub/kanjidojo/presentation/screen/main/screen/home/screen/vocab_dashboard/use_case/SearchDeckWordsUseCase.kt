package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import io.github.arseniishub.kanjidojo.core.app_data.AppDataRepository
import io.github.arseniishub.kanjidojo.core.app_data.data.kanaToHiragana
import io.github.arseniishub.kanjidojo.core.srs.VocabSrsManager
import io.github.arseniishub.kanjidojo.core.user_data.database.MIN_DICTIONARY_GLOSS_QUERY_LENGTH
import io.github.arseniishub.kanjidojo.core.user_data.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.user_data.database.matchesVocabQuery

interface SearchDeckWordsUseCase {
    suspend operator fun invoke(query: String): List<VocabDeckSearchGroupData>
}

data class VocabDeckSearchGroupData(
    val deckId: Long,
    val title: String,
    val words: List<VocabDeckSearchWordData>
)

data class VocabDeckSearchWordData(
    val cardId: Long,
    val kanjiReading: String?,
    val kanaReading: String,
    val meaning: String?,
    val dictionaryId: Long?
)

class DefaultSearchDeckWordsUseCase(
    private val vocabSrsManager: VocabSrsManager,
    private val vocabPracticeRepository: VocabPracticeRepository,
    private val appDataRepository: AppDataRepository,
    private val coroutineContext: CoroutineContext = Dispatchers.IO
) : SearchDeckWordsUseCase {

    override suspend fun invoke(query: String): List<VocabDeckSearchGroupData> = withContext(coroutineContext) {

        val normalizedQuery = query.trim().kanaToHiragana()
        if (normalizedQuery.isEmpty()) return@withContext emptyList()

        val cardsById = vocabPracticeRepository.getAllCards()
            .associateBy { it.cardId }

        // Most deck words have no stored meaning, so matching against the
        // dictionary glosses is what makes meaning-search work at all. The
        // map is cached by the repository and only needed once the query is
        // long enough to consult glosses.
        val glossesByWordId = if (normalizedQuery.length >= MIN_DICTIONARY_GLOSS_QUERY_LENGTH) {
            appDataRepository.getVocabGlosses()
        } else {
            emptyMap()
        }

        vocabSrsManager.getDecks()
            .decks
            .mapNotNull { deck ->
                val words = deck.items
                    .mapNotNull { cardId -> cardsById[cardId] }
                    .filter { it.data.matchesVocabQuery(normalizedQuery, glossesByWordId[it.data.dictionaryId ?: -1]) }
                    .map { card ->
                        VocabDeckSearchWordData(
                            cardId = card.cardId,
                            kanjiReading = card.data.kanjiReading,
                            kanaReading = card.data.kanaReading,
                            meaning = card.data.meaning,
                            dictionaryId = card.data.dictionaryId
                        )
                    }

                if (words.isEmpty()) {
                    null
                } else {
                    VocabDeckSearchGroupData(
                        deckId = deck.id,
                        title = deck.title,
                        words = words
                    )
                }
            }
    }

}
