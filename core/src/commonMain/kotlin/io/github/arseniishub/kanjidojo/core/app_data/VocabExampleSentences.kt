package io.github.arseniishub.kanjidojo.core.app_data

import io.github.arseniishub.kanjidojo.core.user_data.database.MIN_DICTIONARY_GLOSS_QUERY_LENGTH

/**
 * Which query the example-sentence loader runs for a word:
 *
 * - [COMBINED] — the tiered query (curated sense examples, then lemma-indexed
 *   corpus sentences, then surface substring matches, each tier excluding
 *   sentences a higher one already provides) for a word with a dictionary
 *   entry. For entries with several kanji spellings, the curated and lemma
 *   tiers are word-wide: they only serve sentences that spell the card's own
 *   form, falling back to the entry-wide pool when nothing matches.
 * - [SURFACE] — plain substring matching on the typed reading, for manually
 *   added words whose reading resolved to no entry.
 * - [NONE] — nothing usable: no dictionary entry and a surface too short to
 *   search (manually added words with a one-character reading, say).
 */
enum class VocabExampleSentenceSource {
    COMBINED,
    SURFACE,
    NONE
}

/**
 * Pure selection policy — the repository call sites only decide which query to
 * run, so the rules stay unit-testable without a database.
 *
 * [entryId] is the word's dictionary entry: the stored word_id for dictionary
 * words, or the entry a manually added word's reading resolved to (null when
 * it resolved to nothing).
 *
 * The minimum-length floor applies only to unresolved manual words: their
 * surface is free-form user input (typos, one-character junk). Dictionary
 * words and resolved manual words keep the legacy surface fallback at any
 * length — dropping it would silently empty the examples of single-kanji
 * words (人, 日, 木) that the lemma table doesn't cover.
 */
fun selectVocabExampleSentenceSource(
    entryId: Long?,
    surface: String?
): VocabExampleSentenceSource = when {
    entryId != null -> VocabExampleSentenceSource.COMBINED
    surface != null && surface.length >= MIN_DICTIONARY_GLOSS_QUERY_LENGTH ->
        VocabExampleSentenceSource.SURFACE
    else -> VocabExampleSentenceSource.NONE
}

/**
 * The dictionary entry whose sentences should be loaded: the stored word_id
 * when present, otherwise the entry the surface reading resolves to — that
 * lets manually added words (no word_id) reach the curated/lemma sources too.
 */
suspend fun AppDataRepository.resolveVocabExampleEntryId(
    dictionaryId: Long?,
    surface: String?
): Long? = dictionaryId
    ?: surface?.let { getVocabEntryIdForReading(it) }

/**
 * Up to [limit] example sentences for the word, best first — curated sense
 * examples, then lemma-indexed corpus sentences, then surface substring
 * matches; within a tier, sentences are ordered by corpus score, like every
 * other sentence list in the app.
 *
 * [surface] is the word's display form (kanji reading when present, else the
 * kana reading). For dictionary entries with several kanji spellings, the
 * curated and lemma tiers only serve sentences that spell this form; its
 * leading ideograph run ([vocabFormKanjiPrefix]) drives the lemma matching.
 */
suspend fun AppDataRepository.loadVocabExampleSentences(
    dictionaryId: Long?,
    surface: String?,
    limit: Int
): List<Sentence> {
    val entryId = resolveVocabExampleEntryId(dictionaryId, surface)
    return when (selectVocabExampleSentenceSource(entryId, surface)) {
        VocabExampleSentenceSource.COMBINED -> getVocabExampleSentences(
            entryId = entryId!!,
            surface = surface.orEmpty(),
            formPrefix = surface.orEmpty().vocabFormKanjiPrefix(),
            limit = limit
        )
        VocabExampleSentenceSource.SURFACE -> getSentencesWithText(
            text = surface!!,
            offset = 0,
            limit = limit
        )
        VocabExampleSentenceSource.NONE -> emptyList()
    }
}

/**
 * The leading run of kanji (CJK ideographs) in a word form — the part that
 * distinguishes it from sibling spellings of the same dictionary entry, e.g.
 * 球 for 球【たま】 under an entry also spelled 弾/玉. Empty when the form
 * starts with kana, which switches lemma matching to exact-token comparison.
 */
fun String.vocabFormKanjiPrefix(): String {
    var end = 0
    while (end < length && this[end].isIdeograph()) end++
    return substring(0, end)
}

private fun Char.isIdeograph(): Boolean =
    this in '\u4E00'..'\u9FFF' || this == '\u3005'