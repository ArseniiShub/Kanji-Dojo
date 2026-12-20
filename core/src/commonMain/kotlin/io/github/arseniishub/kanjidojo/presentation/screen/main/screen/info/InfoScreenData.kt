package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info

import androidx.compose.ui.graphics.Path
import io.github.arseniishub.kanjidojo.core.appData.Sentence
import io.github.arseniishub.kanjidojo.core.appData.VocabSimilarWords
import io.github.arseniishub.kanjidojo.core.appData.data.DetailedJapaneseWord
import io.github.arseniishub.kanjidojo.core.appData.data.DetailedVocabReading
import io.github.arseniishub.kanjidojo.core.appData.data.JapaneseWord
import io.github.arseniishub.kanjidojo.core.japanese.CharacterClassification
import io.github.arseniishub.kanjidojo.core.japanese.KanaReading
import io.github.arseniishub.kanjidojo.core.srs.SrsItemStatus
import io.github.arseniishub.kanjidojo.presentation.common.Paginateable
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.KanjiRadicalsSectionData
import kotlinx.serialization.Serializable

@Serializable
sealed interface InfoScreenData {

    @Serializable
    data class Letter(val letter: String) : InfoScreenData

    @Serializable
    data class Vocab(
        val id: Long?,
        val kanjiReading: String?,
        val kanaReading: String?,
        val meaning: String? = null,
        val manualWordId: Long? = null,
    ) : InfoScreenData
}

fun JapaneseWord.toInfoScreenData() = InfoScreenData.Vocab(
    id = id,
    kanjiReading = reading.kanjiReading,
    kanaReading = reading.kanaReading,
)

sealed interface LetterInfoData {

    val character: String
    val strokes: List<Path>

    val vocab: Paginateable<JapaneseWord>
    val sentences: Paginateable<Sentence>

    data class Kana(
        override val character: String,
        override val strokes: List<Path>,
        val kanaSystem: CharacterClassification.Kana,
        val reading: KanaReading,
        override val vocab: Paginateable<JapaneseWord>,
        override val sentences: Paginateable<Sentence>,
    ) : LetterInfoData

    data class Kanji(
        override val character: String,
        override val strokes: List<Path>,
        val on: List<String>,
        val kun: List<String>,
        val meanings: List<String>,
        val grade: Int?,
        val jlptLevel: Int?,
        val frequency: Int?,
        val radicalsSectionData: KanjiRadicalsSectionData,
        val displayRadicals: List<String>,
        override val vocab: Paginateable<JapaneseWord>,
        override val sentences: Paginateable<Sentence>,
    ) : LetterInfoData
}

data class VocabInfoData(
    val word: JapaneseWord,
    val senseList: List<Sense>,
    val detailedJapaneseWord: DetailedJapaneseWord,
    val sentences: Paginateable<Sentence>,
    /**
     * True when the word is absent from the bundled dictionary and the data
     * shown is the user-provided one from the manually added card.
     */
    val manuallyAdded: Boolean = false,
    /**
     * The decks that contain the word, one row per matching deck entry, each
     * with the word's SRS state in that deck for the selected practice type.
     */
    val decks: List<DeckState> = emptyList(),
    /**
     * Loads the dictionary words sharing the viewed word's kana reading — the
     * mechanical "Homophones" section. Called lazily when the section is
     * first expanded; every word gets the loader, words without homophones
     * simply load an empty list.
     */
    val loadHomophones: suspend () -> List<JapaneseWord> = { emptyList() },
    /**
     * Curated similar-meaning groups shown in the "Similar meanings" section
     * (collapsed by default): each group is headed by one sense of the word
     * and its description, then lists the other words similar to that sense.
     */
    val similarWords: VocabSimilarWords = VocabSimilarWords(emptyList()),
) {

    data class Sense(
        val glossary: String,
        val otherReadings: List<DetailedVocabReading>,
        val pos: String?,
        /**
         * True when the sense carries the JMdict vulgar tag; the UI renders a
         * register warning badge for it.
         */
        val isVulgar: Boolean = false,
    )

    data class DeckState(
        val entryId: Long,
        val deckTitle: String,
        val entryKanji: String?,
        val entryKana: String,
        val status: SrsItemStatus,
    )
}
