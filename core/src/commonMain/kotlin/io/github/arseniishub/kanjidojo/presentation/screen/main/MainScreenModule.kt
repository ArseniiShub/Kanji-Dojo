package io.github.arseniishub.kanjidojo.presentation.screen.main

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import org.koin.dsl.module

val mainScreenModule = module {

    multiplatformViewModel<MainContract.ViewModel> {
        MainScreenViewModel(
            viewModelScope = it.component1(),
            migrationObservable = get(),
            syncManager = get(),
        )
    }
}
