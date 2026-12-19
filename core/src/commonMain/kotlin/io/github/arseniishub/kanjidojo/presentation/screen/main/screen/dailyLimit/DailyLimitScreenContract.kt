package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.dailyLimit

import androidx.compose.runtime.MutableState
import io.github.arseniishub.kanjidojo.presentation.common.ScreenLetterPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import kotlinx.coroutines.flow.StateFlow

interface DailyLimitScreenContract {

    interface ViewModel {
        val state: StateFlow<ScreenState>
        fun saveChanges()
    }

    sealed interface ScreenState {

        object Loading : ScreenState

        data class Loaded(
            val enabled: MutableState<Boolean>,
            val isLetterLimitCombined: MutableState<Boolean>,
            val letterCombined: LimitItem,
            val letterSeparate: Map<ScreenLetterPracticeType, LimitItem>,
            val isVocabLimitCombined: MutableState<Boolean>,
            val vocabCombined: LimitItem,
            val vocabSeparate: Map<ScreenVocabPracticeType, LimitItem>,
        ) : ScreenState

        object Saving : ScreenState

        object Done : ScreenState
    }
}
