package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search

import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.presentation.common.PaginatableJapaneseWordList
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreenContract.ScreenState

class SearchViewModel(
    private val viewModelScope: CoroutineScope,
    private val processInputUseCase: SearchScreenContract.ProcessInputUseCase,
    private val loadMoreWordsUseCase: SearchScreenContract.LoadMoreWordsUseCase
) : SearchScreenContract.ViewModel {

    private val searchQueriesChannel = Channel<String>(Channel.BUFFERED)
    private val loadMoreWordsChannel = Channel<Int>(Channel.RENDEZVOUS, BufferOverflow.DROP_LATEST)

    override val state = mutableStateOf(
        ScreenState(
            isLoading = false,
            characters = emptyList(),
            words = mutableStateOf(PaginatableJapaneseWordList(0, emptyList())),
            query = ""
        )
    )

    init {
        handleSearchQueries()
        handleLoadMoreWordsRequests()
    }

    override fun search(input: String) {
        Logger.d("sending input $input")
        searchQueriesChannel.trySend(input)
    }

    override fun loadMoreWords() {
        Logger.d(">>")
        val currentState = state.value.words.value
        loadMoreWordsChannel.trySend(currentState.items.size)
    }

    private fun handleSearchQueries() = viewModelScope.launch {
        searchQueriesChannel.consumeAsFlow()
            .distinctUntilChanged()
            .onEach {
                Logger.d("loading for $it")
                state.value = state.value.copy(isLoading = true)
            }
            .collectLatest { input ->
                kotlin.runCatching {
                    /***
                     * Async is not interrupted here, it executes completelly but result is ignored,
                     * runInterruptible doesn't work as well, TODO interrupt
                     * More details: https://github.com/Kotlin/kotlinx.coroutines/issues/3109
                     */
                    Logger.d("start searching for $input")
                    async(coroutineContext + Dispatchers.IO) {
                        Logger.d("processing input $input in background")
                        val result = processInputUseCase.process(input)
                        Logger.d("finished searching for $input")
                        result
                    }.also {
                        Logger.d("applying new state for $input")
                        state.value = it.await()
                    }
                }.onFailure { Logger.d("search for $input was interrupted, reason[$it]") }
            }
    }

    private fun handleLoadMoreWordsRequests() = viewModelScope.launch {
        loadMoreWordsChannel.consumeAsFlow()
            .collect { loadMoreWordsUseCase.loadMore(state.value) }
    }

}