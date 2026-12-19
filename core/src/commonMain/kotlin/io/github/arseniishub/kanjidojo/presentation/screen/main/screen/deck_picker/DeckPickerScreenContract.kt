package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker

import kotlinx.coroutines.flow.StateFlow
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.data.DeckPickerCategory
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.data.DeckPickerScreenConfiguration

interface DeckPickerScreenContract {

    interface ViewModel {
        val state: StateFlow<ScreenState>
        fun loadData(configuration: DeckPickerScreenConfiguration)
    }

    sealed class ScreenState {

        object Loading : ScreenState()

        data class Loaded(
            val categories: List<DeckPickerCategory>
        ) : ScreenState()

    }

}

