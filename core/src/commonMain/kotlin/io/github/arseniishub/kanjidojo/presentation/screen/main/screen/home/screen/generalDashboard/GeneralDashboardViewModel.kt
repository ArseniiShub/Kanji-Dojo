package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard

import io.github.arseniishub.kanjidojo.core.RefreshableData
import io.github.arseniishub.kanjidojo.presentation.LifecycleAwareViewModel
import io.github.arseniishub.kanjidojo.presentation.LifecycleState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.GeneralDashboardScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.useCase.SubscribeOnGeneralDashboardScreenDataUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class GeneralDashboardViewModel(
    viewModelScope: CoroutineScope,
    subscribeOnScreenDataUseCase: SubscribeOnGeneralDashboardScreenDataUseCase,
) : GeneralDashboardScreenContract.ViewModel,
    LifecycleAwareViewModel {

    private val _state = MutableStateFlow<ScreenState>(ScreenState.Loading)

    override val state: StateFlow<ScreenState> = _state
    override val lifecycleState = MutableStateFlow(LifecycleState.Hidden)

    init {
        subscribeOnScreenDataUseCase(viewModelScope, lifecycleState)
            .onEach { refreshableData ->
                when (refreshableData) {
                    is RefreshableData.Loading -> _state.value = ScreenState.Loading
                    is RefreshableData.Loaded -> _state.value = refreshableData.value
                }
            }
            .launchIn(viewModelScope)
    }
}
