package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.use_case.DefaultGetDeckPickerCategoriesUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.use_case.GetDeckPickerCategoriesUseCase

val deckPickerScreenModule = module {

    factory<GetDeckPickerCategoriesUseCase> {
        DefaultGetDeckPickerCategoriesUseCase(appDataRepository = get())
    }

    multiplatformViewModel<DeckPickerScreenContract.ViewModel> {
        DeckPickerViewModel(
            viewModelScope = it.component1(),
            getDeckPickerCategoriesUseCase = get()
        )
    }

}