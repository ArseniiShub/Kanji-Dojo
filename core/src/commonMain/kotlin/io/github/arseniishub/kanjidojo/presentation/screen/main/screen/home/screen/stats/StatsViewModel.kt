package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import io.github.arseniishub.kanjidojo.core.RefreshableData
import io.github.arseniishub.kanjidojo.presentation.LifecycleAwareViewModel
import io.github.arseniishub.kanjidojo.presentation.LifecycleState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.StatsScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.use_case.SubscribeOnStatsDataUseCase

class StatsViewModel(
    viewModelScope: CoroutineScope,
    subscribeOnStatsDataUseCase: SubscribeOnStatsDataUseCase,
) : StatsScreenContract.ViewModel, LifecycleAwareViewModel {

    override val lifecycleState: MutableStateFlow<LifecycleState> =
        MutableStateFlow(LifecycleState.Hidden)

    private val _state = MutableStateFlow<ScreenState>(ScreenState.Loading)
    override val state: StateFlow<ScreenState> = _state

    init {
        subscribeOnStatsDataUseCase(lifecycleState)
            .map {
                when (it) {
                    is RefreshableData.Loading -> ScreenState.Loading
                    is RefreshableData.Loaded -> ScreenState.Loaded(it.value)
                }
            }
            .onEach { _state.value = it }
            .launchIn(viewModelScope)
    }

}