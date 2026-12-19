package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info

import androidx.compose.runtime.State
import io.ktor.http.URLProtocol
import io.ktor.http.appendPathSegments
import io.ktor.http.buildUrl
import kotlinx.coroutines.CoroutineScope

interface InfoScreenContract {

    companion object {

        const val LIST_PAGE_ITEMS_COUNT: Int = 50
        const val LIST_PREFETCH_DISTANCE: Int = 50

        /**
         * Maximum number of example sentences shown for a word: the best 30
         * (curated, then lemma, then surface — deduplicated), not a target, so
         * words with fewer examples keep showing all of them.
         */
        const val VOCAB_EXAMPLES_LIMIT: Int = 30

        fun getJishoSearchUrl(searchTerm: String): String {
            val url = buildUrl {
                protocol = URLProtocol.HTTPS
                host = "jisho.org"
                appendPathSegments("search", searchTerm)
            }
            return url.toString()
        }
    }

    interface ViewModel {
        val state: State<ScreenState>
        fun makeDeckEntryDue(entryId: Long)
    }

    sealed interface ScreenState {

        data object Loading : ScreenState

        data class NoData(val data: InfoScreenData) : ScreenState

        sealed interface Loaded : ScreenState {

            data class Letter(val data: LetterInfoData) : Loaded

            data class Vocab(val data: VocabInfoData) : Loaded
        }
    }

    interface LoadLetterStateUseCase {
        suspend operator fun invoke(character: String, coroutineScope: CoroutineScope): ScreenState
    }

    interface LoadVocabStateUseCase {
        suspend operator fun invoke(data: InfoScreenData.Vocab, coroutineScope: CoroutineScope): ScreenState
    }

    interface MakeDeckEntryDueUseCase {
        suspend operator fun invoke(entryId: Long)
    }
}
