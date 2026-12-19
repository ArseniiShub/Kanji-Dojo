package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker

import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.DeckPickerScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.DeckPickerScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.useCase.GetDeckPickerCategoriesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class DeckPickerViewModel(
    private val viewModelScope: CoroutineScope,
    private val getDeckPickerCategoriesUseCase: GetDeckPickerCategoriesUseCase,
) : DeckPickerScreenContract.ViewModel {

    private val _state = MutableStateFlow<ScreenState>(ScreenState.Loading)
    override val state: StateFlow<ScreenState> = _state

    private lateinit var configuration: DeckPickerScreenConfiguration

    override fun loadData(configuration: DeckPickerScreenConfiguration) {
        if (::configuration.isInitialized) return
        this.configuration = configuration

        viewModelScope.launch {
            _state.value = ScreenState.Loaded(
                categories = getDeckPickerCategoriesUseCase(configuration),
            )
        }
    }
}
