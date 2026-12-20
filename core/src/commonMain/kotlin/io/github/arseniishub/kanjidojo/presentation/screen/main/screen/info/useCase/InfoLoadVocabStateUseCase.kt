package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.useCase

import io.github.arseniishub.kanjidojo.core.appData.AppDataRepository
import io.github.arseniishub.kanjidojo.core.appData.data.DetailedJapaneseWord
import io.github.arseniishub.kanjidojo.core.appData.data.DetailedVocabReading
import io.github.arseniishub.kanjidojo.core.appData.data.JapaneseWord
import io.github.arseniishub.kanjidojo.core.appData.data.VULGAR_MISCELLANEOUS_TAG
import io.github.arseniishub.kanjidojo.core.appData.data.VocabReading
import io.github.arseniishub.kanjidojo.core.appData.paginateableVocabExampleSentences
import io.github.arseniishub.kanjidojo.core.srs.SrsCardRepository
import io.github.arseniishub.kanjidojo.core.srs.VocabSrsManager
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.VocabInfoData
import kotlinx.coroutines.CoroutineScope

class InfoLoadVocabStateUseCase(
    private val appDataRepository: AppDataRepository,
    private val vocabPracticeRepository: VocabPracticeRepository,
    private val srsCardRepository: SrsCardRepository,
    private val vocabSrsManager: VocabSrsManager,
    private val appPreferences: PreferencesContract.AppPreferences,
) : InfoScreenContract.LoadVocabStateUseCase {

    override suspend fun invoke(data: InfoScreenData.Vocab, coroutineScope: CoroutineScope): ScreenState {
        // A manual word is one the user typed in: it carries the meaning entered
        // with the card and no dictionary id. Show only that entered content —
        // never the dictionary's senses, homophones or sentences for a form the
        // dictionary happens to know.
        val manualMeaning = data.meaning?.takeIf { it.isNotBlank() }
        if (data.id == null && manualMeaning != null) {
            return buildManualWordInfoData(data, manualMeaning, coroutineScope)
        }

        // Dictionary-backed word. A bare reading with no dictionary id and no
        // entered meaning (e.g. a word's furigana clicked as a "letter") is looked
        // up by text.
        val targetWord = when {
            data.id == null || data.kanaReading == null ->
                appDataRepository.findWords(null, data.kanjiReading, data.kanaReading).firstOrNull()

            else -> appDataRepository.getWord(data.id, data.kanjiReading, data.kanaReading)
        } ?: return ScreenState.NoData(data)

        val detailedWord = appDataRepository.getDetailedWord(targetWord.id)
            ?: return ScreenState.NoData(data)

        val reading = targetWord.reading
        val matchingSenses = detailedWord.senseList
            .filter { vocabSense -> vocabSense.readings.any { it.matches(reading) } }
            .map {
                VocabInfoData.Sense(
                    glossary = it.glossary.joinToString(),
                    otherReadings = it.readings.filterNot { it.matches(reading) },
                    pos = it.partOfSpeechList.joinToString().takeIf { it.isNotEmpty() },
                    isVulgar = it.miscellaneous.contains(VULGAR_MISCELLANEOUS_TAG),
                )
            }

        val sentencePaginateable = appDataRepository.paginateableVocabExampleSentences(
            dictionaryWordId = targetWord.id,
            coroutineScope = coroutineScope,
            pageSize = InfoScreenContract.LIST_PAGE_ITEMS_COUNT,
        )

        val vocabInfoData = VocabInfoData(
            word = targetWord,
            senseList = matchingSenses,
            detailedJapaneseWord = detailedWord,
            sentences = sentencePaginateable,
            decks = loadDeckStates(
                kanji = reading.kanjiReading,
                kana = reading.kanaReading,
                dictionaryWordId = targetWord.id,
            ),
            similarWords = appDataRepository.getVocabSimilarWords(entryId = targetWord.id),
            loadHomophones = {
                appDataRepository.getVocabWordsWithReading(
                    reading = reading.kanaReading,
                    entryId = targetWord.id,
                )
            },
        )

        return ScreenState.Loaded.Vocab(vocabInfoData)
    }

    /**
     * The details of a word the user added manually: the entered form and
     * meaning only, with no dictionary data — even when the dictionary happens
     * to know the same form.
     */
    private suspend fun buildManualWordInfoData(
        data: InfoScreenData.Vocab,
        meaning: String,
        coroutineScope: CoroutineScope,
    ): ScreenState {
        val reading = VocabReading(
            kanjiReading = data.kanjiReading,
            kanaReading = data.kanaReading.orEmpty(),
            furigana = null,
        )
        val word = JapaneseWord(
            id = data.id ?: 0,
            reading = reading,
            glossary = listOf(meaning),
            partOfSpeechList = emptyList(),
        )
        val vocabInfoData = VocabInfoData(
            word = word,
            senseList = listOf(
                VocabInfoData.Sense(
                    glossary = meaning,
                    otherReadings = emptyList(),
                    pos = null,
                ),
            ),
            detailedJapaneseWord = DetailedJapaneseWord(
                id = data.id ?: 0,
                senseList = emptyList(),
            ),
            sentences = appDataRepository.paginateableVocabExampleSentences(
                dictionaryWordId = null,
                coroutineScope = coroutineScope,
                pageSize = InfoScreenContract.LIST_PAGE_ITEMS_COUNT,
            ),
            manuallyAdded = true,
            decks = loadDeckStates(
                kanji = data.kanjiReading,
                kana = data.kanaReading.orEmpty(),
                // null dictionaryWordId: a manual word is identified by its displayed
                // form — the repository resolves it through the manual word registry
                dictionaryWordId = null,
            ),
        )
        return ScreenState.Loaded.Vocab(vocabInfoData)
    }

    /**
     * The decks that contain the word, with its SRS state per deck entry for the
     * practice type selected on the Vocab tab — the same state the dashboard shows.
     */
    private suspend fun loadDeckStates(
        kanji: String?,
        kana: String,
        dictionaryWordId: Long?,
    ): List<VocabInfoData.DeckState> {
        val practiceType = ScreenVocabPracticeType
            .from(appPreferences.vocabDashboardPracticeType.get())
            .dataType
        // Same deck order as the Vocab dashboard (position, or last review date
        // depending on the sort preference) — getDecks() returns the decks sorted.
        // Entries of one deck keep their SQL order (id DESC).
        val orderIndex = vocabSrsManager.getDecks().decks
            .withIndex().associate { (index, deck) -> deck.id to index }
        return vocabPracticeRepository
            .getDecksContainingEntry(kanji = kanji, kana = kana, dictionaryWordId = dictionaryWordId)
            .sortedBy { orderIndex[it.deckId] ?: Int.MAX_VALUE }
            .map { entry ->
                val card = srsCardRepository.get(practiceType.toSrsKey(entry.entryId))
                VocabInfoData.DeckState(
                    entryId = entry.entryId,
                    deckTitle = entry.deckTitle,
                    entryKanji = entry.kanji,
                    entryKana = entry.kana,
                    status = vocabSrsManager.getSrsStatus(card),
                )
            }
    }

    private fun DetailedVocabReading.matches(vocabReading: VocabReading): Boolean =
        kanji == vocabReading.kanjiReading && kana == vocabReading.kanaReading
}
