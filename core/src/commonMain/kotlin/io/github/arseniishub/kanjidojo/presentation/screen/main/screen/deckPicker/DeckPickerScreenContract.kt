package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker

import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.DeckPickerCategory
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.DeckPickerScreenConfiguration
import kotlinx.coroutines.flow.StateFlow

interface DeckPickerScreenContract {

    interface ViewModel {
        val state: StateFlow<ScreenState>
        fun loadData(configuration: DeckPickerScreenConfiguration)
    }

    sealed class ScreenState {

        object Loading : ScreenState()

        data class Loaded(val categories: List<DeckPickerCategory>) : ScreenState()
    }
}
