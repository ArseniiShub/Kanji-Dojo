package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.useCase

import androidx.compose.runtime.MutableState
import io.github.arseniishub.kanjidojo.core.appData.AppDataRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreenContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class SearchScreenLoadMoreWordsUseCase(private val appDataRepository: AppDataRepository) :
    SearchScreenContract.LoadMoreWordsUseCase {

    override suspend fun loadMore(state: SearchScreenContract.ScreenState) {
        val wordsState = state.words as MutableState
        val currentWords = wordsState.value
        wordsState.value = withContext(Dispatchers.IO) {
            val newItems = currentWords.items + appDataRepository.getWordsWithText(
                text = state.query,
                offset = currentWords.items.size,
                limit = SearchScreenContract.LOAD_MORE_WORDS_COUNT,
            )
            currentWords.copy(items = newItems)
        }
    }
}
