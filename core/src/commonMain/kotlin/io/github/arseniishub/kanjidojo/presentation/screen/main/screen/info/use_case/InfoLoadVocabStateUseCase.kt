package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.use_case

import kotlinx.coroutines.CoroutineScope
import io.github.arseniishub.kanjidojo.core.app_data.AppDataRepository
import io.github.arseniishub.kanjidojo.core.app_data.loadVocabExampleSentences
import io.github.arseniishub.kanjidojo.core.app_data.data.DetailedJapaneseWord
import io.github.arseniishub.kanjidojo.core.app_data.data.DetailedVocabReading
import io.github.arseniishub.kanjidojo.core.app_data.data.JapaneseWord
import io.github.arseniishub.kanjidojo.core.app_data.data.VocabReading
import io.github.arseniishub.kanjidojo.core.app_data.data.VulgarMiscellaneousTag
import io.github.arseniishub.kanjidojo.core.srs.SrsCardRepository
import io.github.arseniishub.kanjidojo.core.srs.VocabSrsManager
import io.github.arseniishub.kanjidojo.core.user_data.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.paginateable
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.VocabInfoData

class InfoLoadVocabStateUseCase(
    private val appDataRepository: AppDataRepository,
    private val vocabPracticeRepository: VocabPracticeRepository,
    private val srsCardRepository: SrsCardRepository,
    private val vocabSrsManager: VocabSrsManager,
    private val appPreferences: PreferencesContract.AppPreferences
) : InfoScreenContract.LoadVocabStateUseCase {

    override suspend fun invoke(
        data: InfoScreenData.Vocab,
        coroutineScope: CoroutineScope
    ): ScreenState {

        val targetWord: JapaneseWord = when {
            data.id == null || data.kanaReading == null -> appDataRepository
                .findWords(null, data.kanjiReading, data.kanaReading)
                .firstOrNull()

            else -> appDataRepository.getWord(data.id, data.kanjiReading, data.kanaReading)
        } ?: return data.meaning
            ?.takeIf { it.isNotBlank() }
            ?.let { buildManualWordInfoData(data, it, coroutineScope) }
            ?: ScreenState.NoData(data)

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
                    isVulgar = it.miscellaneous.contains(VulgarMiscellaneousTag)
                )
            }

        val sentenceSurface = reading.kanjiReading ?: reading.kanaReading
        // Best VocabExamplesLimit sentences (curated, then lemma, then surface,
        // deduplicated); the header count shows what's actually listed.
        val sentences = appDataRepository.loadVocabExampleSentences(
            dictionaryId = targetWord.id,
            surface = sentenceSurface,
            limit = InfoScreenContract.VocabExamplesLimit
        )
        val sentencePaginateable = paginateable(
            coroutineScope = coroutineScope,
            limit = sentences.size,
            initial = sentences,
            load = { emptyList() }
        )

        val vocabInfoData = VocabInfoData(
            word = targetWord,
            senseList = matchingSenses,
            detailedJapaneseWord = detailedWord,
            sentences = sentencePaginateable,
            decks = loadDeckStates(
                kanji = reading.kanjiReading,
                kana = reading.kanaReading,
                wordId = targetWord.id
            ),
            similarWords = appDataRepository.getVocabSimilarWords(entryId = targetWord.id),
            loadHomophones = {
                appDataRepository.getVocabWordsWithReading(
                    reading = reading.kanaReading,
                    entryId = targetWord.id
                )
            }
        )

        return ScreenState.Loaded.Vocab(vocabInfoData)
    }

    /**
     * Fallback for words the user added manually that are not in the bundled
     * dictionary: show the word and the user-provided meaning without any
     * dictionary data.
     */
    private suspend fun buildManualWordInfoData(
        data: InfoScreenData.Vocab,
        meaning: String,
        coroutineScope: CoroutineScope
    ): ScreenState {
        val reading = VocabReading(
            kanjiReading = data.kanjiReading,
            kanaReading = data.kanaReading.orEmpty(),
            furigana = null
        )
        val word = JapaneseWord(
            id = data.id ?: 0,
            reading = reading,
            glossary = listOf(meaning),
            partOfSpeechList = emptyList()
        )
        // Manually added words go through the same loader: when the typed
        // reading resolves to a dictionary entry they get its curated/lemma/
        // surface sentences, otherwise surface matching on the reading is the
        // only source, gated by the same minimum length as gloss search to
        // keep one-character junk out.
        val manualSurface = data.kanjiReading ?: data.kanaReading
        val manualSentences = appDataRepository.loadVocabExampleSentences(
            dictionaryId = null,
            surface = manualSurface,
            limit = InfoScreenContract.VocabExamplesLimit
        )
        val vocabInfoData = VocabInfoData(
            word = word,
            senseList = listOf(
                VocabInfoData.Sense(
                    glossary = meaning,
                    otherReadings = emptyList(),
                    pos = null
                )
            ),
            detailedJapaneseWord = DetailedJapaneseWord(
                id = data.id ?: 0,
                senseList = emptyList()
            ),
            sentences = paginateable(
                coroutineScope = coroutineScope,
                limit = manualSentences.size,
                initial = manualSentences,
                load = { emptyList() }
            ),
            manuallyAdded = true,
            decks = loadDeckStates(
                kanji = data.kanjiReading,
                kana = data.kanaReading.orEmpty(),
                // null wordId: a manual word is identified by its displayed form —
                // the repository resolves it through the manual word registry
                wordId = null
            ),
            loadHomophones = {
                appDataRepository.getVocabWordsWithReading(
                    reading = reading.kanaReading,
                    entryId = word.id
                )
            }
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
        wordId: Long?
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
            .getDecksContainingEntry(kanji = kanji, kana = kana, wordId = wordId)
            .sortedBy { orderIndex[it.deckId] ?: Int.MAX_VALUE }
            .map { entry ->
                val card = srsCardRepository.get(practiceType.toSrsKey(entry.entryId))
                VocabInfoData.DeckState(
                    entryId = entry.entryId,
                    deckTitle = entry.deckTitle,
                    entryKanji = entry.kanji,
                    entryKana = entry.kana,
                    status = vocabSrsManager.getSrsStatus(card)
                )
            }
    }

    private fun DetailedVocabReading.matches(vocabReading: VocabReading): Boolean {
        return kanji == vocabReading.kanjiReading && kana == vocabReading.kanaReading
    }

}