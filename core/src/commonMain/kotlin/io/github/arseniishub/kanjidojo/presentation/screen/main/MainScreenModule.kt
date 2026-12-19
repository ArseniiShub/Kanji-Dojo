package io.github.arseniishub.kanjidojo.presentation.screen.main

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel

val mainScreenModule = module {

    multiplatformViewModel<MainContract.ViewModel> {
        MainScreenViewModel(
            viewModelScope = it.component1(),
            migrationObservable = get(),
            syncManager = get()
        )
    }

}