package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search

import androidx.compose.runtime.State
import io.github.arseniishub.kanjidojo.presentation.common.PaginatableJapaneseWordList
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.data.RadicalSearchListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.data.SearchByRadicalsResult

interface SearchScreenContract {

    companion object {
        const val INITIAL_WORDS_COUNT = 50
        const val LOAD_MORE_WORDS_COUNT = 50
        const val LOAD_MORE_WORDS_FROM_END_THRESHOLD = 20
    }

    interface ViewModel {

        val state: State<ScreenState>

        fun search(input: String)
        fun loadMoreWords()
    }

    data class ScreenState(
        val isLoading: Boolean,
        val characters: List<String>,
        val words: State<PaginatableJapaneseWordList>,
        val query: String,
    )

    interface ProcessInputUseCase {
        suspend fun process(input: String): ScreenState
    }

    interface LoadRadicalsUseCase {
        suspend fun load(): List<RadicalSearchListItem>
    }

    interface SearchByRadicalsUseCase {
        suspend fun search(radicals: Set<String>): SearchByRadicalsResult
    }

    interface LoadMoreWordsUseCase {
        suspend fun loadMore(state: ScreenState)
    }

    interface UpdateEnabledRadicalsUseCase {
        suspend fun update(
            allRadicals: List<RadicalSearchListItem>,
            selectedRadicals: Set<String>,
        ): List<RadicalSearchListItem>
    }
}
