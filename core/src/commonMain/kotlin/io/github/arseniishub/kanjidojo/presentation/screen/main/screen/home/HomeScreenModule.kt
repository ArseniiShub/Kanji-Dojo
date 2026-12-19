package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import org.koin.dsl.module

val homeScreenModule = module {

    multiplatformViewModel<HomeScreenContract.ViewModel> { parametersHolder ->
        HomeViewModel(
            viewModelScope = parametersHolder.component1(),
            appPreferences = get(),
            syncManager = get(),
        )
    }
}
