package io.github.arseniishub.kanjidojo.presentation.common

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import io.github.arseniishub.kanjidojo.core.logger.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

interface Paginateable<T> {
    /**
     * Full list size, or null when no count query was run — pagination then
     * ends on a short page instead.
     */
    val total: Int?
    val list: StateFlow<List<T>>
    val canLoadMore: StateFlow<Boolean>
    fun loadMore()
}

data class PaginateableState<T>(
    val paginateable: Paginateable<T>,
    val listState: State<List<T>>,
    private val canLoadMoreState: State<Boolean>,
) {

    val total = paginateable.total
    val list: List<T> by listState
    val canLoadMore: Boolean by canLoadMoreState

    fun loadMore() = paginateable.loadMore()
}

@Composable
fun <T> Paginateable<T>.collectAsState(): PaginateableState<T> {
    val listState = list.collectAsState()
    val canLoadMoreState = canLoadMore.collectAsState()
    return remember(this) { PaginateableState(this, listState, canLoadMoreState) }
}

@Composable
fun PaginationLoadLaunchedEffect(listState: LazyListState, prefetchDistance: Int = 50, loadMore: () -> Unit) {
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo }
            .map { it.isNearListEnd(prefetchDistance) }
            .filter { it }
            .collect { loadMore() }
    }
}

@Composable
fun PaginationLoadLaunchedEffect(
    listState: LazyListState,
    prefetchDistance: Int = 50,
    paginateableState: PaginateableState<out Any>,
) {
    LaunchedEffect(paginateableState) {
        Logger.d("starting listening for load more for - ${paginateableState.list.firstOrNull()}")
        snapshotFlow { listState.layoutInfo }
            .map { it.isNearListEnd(prefetchDistance) }
            .filter { it }
            .collect { paginateableState.loadMore() }
    }
}

@Composable
fun PaginationLoadLaunchedEffect(
    listState: LazyListState,
    prefetchDistance: Int = 50,
    paginateableToExpandedStateList: List<Pair<Paginateable<*>, State<Boolean>>>,
) {
    PaginationLoadLaunchedEffect(
        listState = listState,
        prefetchDistance = prefetchDistance,
        loadMore = {
            val loadMoreTargetData = paginateableToExpandedStateList
                .find { (paginateable, isExpandedState) ->
                    isExpandedState.value && paginateable.canLoadMore.value
                }
                ?.first

            loadMoreTargetData?.loadMore()
        },
    )
}

suspend fun <T> paginateable(
    coroutineScope: CoroutineScope,
    pageSize: Int,
    total: Int? = null,
    initial: List<T> = emptyList<T>(),
    loadMoreImmediately: Boolean = false,
    load: suspend (offset: Int) -> List<T>,
): Paginateable<T> {
    val resolvedTotal = total
    var offset = 0
    val loadMoreRequestsChannel = Channel<Unit>(onBufferOverflow = BufferOverflow.DROP_LATEST)

    val list = MutableStateFlow<List<T>>(initial)

    // With a known total a short page does not end the list (the practice
    // queue filters duplicates, so mid-list pages can come up short); without
    // one, a short or empty page is the last page.
    val canLoadMoreState = MutableStateFlow(
        resolvedTotal
            ?.let { initial.size < it }
            // An empty start still owes its first page; a non-empty one is
            // judged as the last load would be.
            ?: (initial.isEmpty() || initial.size == pageSize),
    )

    val loadMoreAction = suspend {
        Logger.d("loading more data")
        withContext(Dispatchers.IO) {
            val extraData = load(offset)
            offset += extraData.size
            list.value = list.value.plus(extraData)
            canLoadMoreState.value = resolvedTotal
                ?.let { list.value.size < it }
                ?: (extraData.size == pageSize)
        }
        Logger.d("loading completed")
    }

    if (loadMoreImmediately) loadMoreAction()

    coroutineScope.launch {
        loadMoreRequestsChannel.consumeAsFlow().collect {
            canLoadMoreState.filter { it }.first()
            loadMoreAction()
        }
    }

    return object : Paginateable<T> {

        override val total: Int? = resolvedTotal
        override val list: StateFlow<List<T>> = list
        override val canLoadMore: StateFlow<Boolean> = canLoadMoreState

        override fun loadMore() {
            coroutineScope.launch { loadMoreRequestsChannel.send(Unit) }
        }
    }
}
