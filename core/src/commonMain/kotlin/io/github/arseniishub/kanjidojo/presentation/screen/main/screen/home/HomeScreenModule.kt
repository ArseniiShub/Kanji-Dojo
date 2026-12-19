package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel

val homeScreenModule = module {

    multiplatformViewModel<HomeScreenContract.ViewModel> { parametersHolder ->
        HomeViewModel(
            viewModelScope = parametersHolder.component1(),
            appPreferences = get(),
            syncManager = get()
        )
    }

}