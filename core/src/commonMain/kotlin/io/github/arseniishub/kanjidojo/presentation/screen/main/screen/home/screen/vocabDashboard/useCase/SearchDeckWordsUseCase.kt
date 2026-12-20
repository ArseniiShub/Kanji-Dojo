package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase

import io.github.arseniishub.kanjidojo.core.appData.AppDataRepository
import io.github.arseniishub.kanjidojo.core.appData.data.kanaToHiragana
import io.github.arseniishub.kanjidojo.core.srs.VocabSrsManager
import io.github.arseniishub.kanjidojo.core.userData.database.MIN_DICTIONARY_GLOSS_QUERY_LENGTH
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.database.matchesVocabQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

interface SearchDeckWordsUseCase {
    suspend operator fun invoke(query: String): List<VocabDeckSearchGroupData>
}

data class VocabDeckSearchGroupData(val deckId: Long, val title: String, val words: List<VocabDeckSearchWordData>)

data class VocabDeckSearchWordData(
    val cardId: Long,
    val kanjiReading: String?,
    val kanaReading: String,
    val meaning: String?,
    val dictionaryWordId: Long?,
    val manualWordId: Long?,
)

class DefaultSearchDeckWordsUseCase(
    private val vocabSrsManager: VocabSrsManager,
    private val vocabPracticeRepository: VocabPracticeRepository,
    private val appDataRepository: AppDataRepository,
    private val coroutineContext: CoroutineContext = Dispatchers.IO,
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
                    .filter {
                        it.data.matchesVocabQuery(
                            normalizedQuery,
                            glossesByWordId[it.data.dictionaryWordId ?: -1],
                        )
                    }
                    .map { card ->
                        VocabDeckSearchWordData(
                            cardId = card.cardId,
                            kanjiReading = card.data.kanjiReading,
                            kanaReading = card.data.kanaReading,
                            meaning = card.data.meaning,
                            dictionaryWordId = card.data.dictionaryWordId,
                            manualWordId = card.data.manualWordId,
                        )
                    }

                if (words.isEmpty()) {
                    null
                } else {
                    VocabDeckSearchGroupData(
                        deckId = deck.id,
                        title = deck.title,
                        words = words,
                    )
                }
            }
    }
}
