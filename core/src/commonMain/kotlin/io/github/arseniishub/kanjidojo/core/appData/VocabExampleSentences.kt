package io.github.arseniishub.kanjidojo.core.appData

import io.github.arseniishub.kanjidojo.presentation.common.Paginateable
import io.github.arseniishub.kanjidojo.presentation.common.paginateable
import kotlinx.coroutines.CoroutineScope

/**
 * Pageable frozen example sentences for a dictionary word: pages of
 * [pageSize], best first — frozen per entry in data/dict/ (one-time
 * conversion; the dictionary sources are static), so loading is one
 * indexed lookup per page. No count query runs: the header shows the loaded amount and a short
 * page ends the list. Manually added words (no dictionary entry) get none
 * by design; backfill-word-ids makes them first-class when sentences matter.
 */
suspend fun AppDataRepository.paginateableVocabExampleSentences(
    dictionaryWordId: Long?,
    coroutineScope: CoroutineScope,
    pageSize: Int,
): Paginateable<Sentence> = paginateable(
    coroutineScope = coroutineScope,
    pageSize = pageSize,
    load = { offset ->
        if (dictionaryWordId == null) {
            emptyList()
        } else {
            getVocabWordExamples(dictionaryWordId, offset, pageSize)
        }
    },
)

/**
 * The single best frozen example sentence for the word, or null when it has
 * none (or is a manual word) — the practice flashcard's example.
 */
suspend fun AppDataRepository.loadVocabExampleSentence(dictionaryWordId: Long?): Sentence? =
    if (dictionaryWordId == null) {
        null
    } else {
        getVocabWordExamples(dictionaryWordId, offset = 0, limit = 1).firstOrNull()
    }
