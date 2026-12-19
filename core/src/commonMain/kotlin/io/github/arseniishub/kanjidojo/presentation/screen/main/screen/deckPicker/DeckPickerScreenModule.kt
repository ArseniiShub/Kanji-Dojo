package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.useCase.DefaultGetDeckPickerCategoriesUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.useCase.GetDeckPickerCategoriesUseCase
import org.koin.dsl.module

val deckPickerScreenModule = module {

    factory<GetDeckPickerCategoriesUseCase> {
        DefaultGetDeckPickerCategoriesUseCase(appDataRepository = get())
    }

    multiplatformViewModel<DeckPickerScreenContract.ViewModel> {
        DeckPickerViewModel(
            viewModelScope = it.component1(),
            getDeckPickerCategoriesUseCase = get(),
        )
    }
}
