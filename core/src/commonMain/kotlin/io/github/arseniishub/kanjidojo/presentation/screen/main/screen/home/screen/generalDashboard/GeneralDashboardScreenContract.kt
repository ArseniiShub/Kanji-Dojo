package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard

import androidx.compose.runtime.MutableState
import kotlinx.coroutines.flow.StateFlow

interface GeneralDashboardScreenContract {

    interface ViewModel {
        val state: StateFlow<ScreenState>
    }

    sealed interface ScreenState {

        data object Loading : ScreenState

        data class Loaded(
            val studyTargets: MutableState<List<StudyTargetState>>,
            val stats: GeneralDashboardStats
        ) : ScreenState

    }

}
