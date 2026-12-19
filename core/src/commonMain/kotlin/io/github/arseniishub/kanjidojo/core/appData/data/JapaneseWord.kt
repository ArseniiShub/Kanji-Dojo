package io.github.arseniishub.kanjidojo.core.appData.data

import kotlinx.serialization.Serializable

@Serializable
data class VocabReading(val kanjiReading: String?, val kanaReading: String, val furigana: FuriganaString?)

@Serializable
data class VocabSense(val glossary: List<String>, val partOfSpeechList: List<String>)

@Serializable
data class JapaneseWord(
    val id: Long,
    val reading: VocabReading,
    val glossary: List<String>,
    val partOfSpeechList: List<String>,
) {

    fun combinedGlossary(): String = glossary.joinToString()
}

/**
 * JMdict miscellaneous tag marking a sense whose gloss is profane, crude, or
 * scatological. The info screen renders it as a register badge; curated in
 * curation/sense_register_marks.tsv (normalized from "vulgar").
 */
const val VULGAR_MISCELLANEOUS_TAG = "vulg"

data class DetailedVocabSense(
    val glossary: List<String>,
    val partOfSpeechList: List<String>,
    val readings: List<DetailedVocabReading>,
    /**
     * Miscellaneous tags carried by the sense; only "vulg" survives in the
     * asset — the other JMdict register tags were never read and were pruned.
     * Read for the vulgar register badge.
     */
    val miscellaneous: Set<String> = emptySet(),
)

data class DetailedVocabReading(
    val elementId: Long,
    val kanji: String?,
    val kana: String,
    val furigana: FuriganaString?,
    val info: Set<VocabReadingInfo>,
    val noKanji: Boolean,
)

enum class VocabReadingInfo(val jmDictValue: String) {
    AtejiReading("ateji"),
    GikunReading("gikun"),
    IrregularOkuriganaUsage("io"),
    IrregularKanaUsage("ik"),
    IrregularKanjiUsage("iK"),
    OutdatedKana("ok"),
    OutdatedKanji("oK"),
    RarelyUsedKanaForm("rk"),
    RarelyUsedKanjiForm("rK"),
    SearchOnlyKanaForm("sk"),
    SearchOnlyKanjiForm("sK"),
}

data class DetailedJapaneseWord(val id: Long, val senseList: List<DetailedVocabSense>)

fun VocabReading.formattedFurigana(): FuriganaString = formattedVocabReading(kanaReading, kanjiReading, furigana)

fun formattedKanaReading(reading: String): String = "【$reading】"

fun formattedVocabReading(
    kanaReading: String,
    kanjiReading: String? = null,
    furigana: FuriganaString? = null,
): FuriganaString = when {
    furigana != null -> {
        furigana
    }

    kanjiReading != null -> buildFuriganaString {
        append(kanjiReading)
        append(formattedKanaReading(kanaReading))
    }

    else -> buildFuriganaString {
        append(kanaReading)
    }
}

fun formattedVocabStringReading(kanaReading: String, kanjiReading: String? = null): String = when {
    kanjiReading != null -> buildString {
        append(kanjiReading)
        append(formattedKanaReading(kanaReading))
    }

    else -> kanaReading
}

private const val DEFINITION_DIVIDER_SYMBOL = "・"

fun formattedVocabDefinition(reading: FuriganaString, glossary: String) = buildFuriganaString {
    append(reading)
    append("$DEFINITION_DIVIDER_SYMBOL ")
    append(glossary)
}

fun formattedVocabDefinition(reading: VocabReading, glossary: String) =
    formattedVocabDefinition(reading.formattedFurigana(), glossary)

fun formattedVocabDefinition(reading: String, glossary: String) = "$reading$DEFINITION_DIVIDER_SYMBOL$glossary"
