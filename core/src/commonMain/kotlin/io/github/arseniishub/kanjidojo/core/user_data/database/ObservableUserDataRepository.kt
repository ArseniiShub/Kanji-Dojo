package io.github.arseniishub.kanjidojo.core.user_data.database

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.mergeSharedFlows
import io.github.arseniishub.kanjidojo.core.user_data.db.UserDataQueries
import kotlin.time.measureTime

open class ObservableUserDataRepository(
    private val databaseManager: UserDataDatabaseContract.Manager,
    coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : ObservableRepository, UserDataDatabaseContract.TransactionScope {

    private val _changesFlow = MutableSharedFlow<Unit>()
    override val changesFlow: SharedFlow<Unit> = mergeSharedFlows(
        coroutineScope,
        _changesFlow,
        databaseManager.databaseChangeEvents
    )

    override suspend fun <T> readTransaction(block: UserDataQueries.() -> T): T =
        databaseManager.readTransaction(block)

    override suspend fun <T> writeTransaction(block: UserDataQueries.() -> T): T =
        databaseManager.writeTransaction(block).also { _changesFlow.emit(Unit) }

}

class CachedUserDataState<T>(
    resetFlow: Flow<Unit>,
    private val provider: suspend () -> T,
    private val debugTitle: String,
    private val isLazy: Boolean = true,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {

    private val _data = MutableStateFlow(coroutineScope.createDeferred())
    val data: StateFlow<Deferred<T>> = _data
    suspend fun await() = data.first().await()

    /**
     * Synchronously replaces the cached value with a fresh (not yet loaded) one.
     *
     * Resets delivered through [resetFlow] are processed asynchronously by a
     * collector on a separate dispatch, so a caller that writes to the
     * underlying data source in this process and immediately reads the cache
     * back would still observe the stale value. Such callers must invalidate
     * the cache this way before re-reading.
     */
    fun invalidate() {
        _data.value = coroutineScope.createDeferred()
    }

    init {
        coroutineScope.launch {
            resetFlow.collectLatest {
                Logger.d("Resetting cache for $debugTitle")
                coroutineScope { _data.emit(createDeferred()) }
            }
        }
    }

    private fun CoroutineScope.createDeferred(): Deferred<T> {
        return async(
            start = if (isLazy) CoroutineStart.LAZY else CoroutineStart.DEFAULT
        ) {
            Logger.d("Updating cache for $debugTitle")
            val value: T
            val time = measureTime { value = provider() }
            Logger.d("Updated cache for $debugTitle, time[$time]")
            value
        }
    }

}