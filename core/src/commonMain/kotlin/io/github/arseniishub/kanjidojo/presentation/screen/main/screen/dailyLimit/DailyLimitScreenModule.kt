package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.dailyLimit

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import org.koin.dsl.module

val dailyLimitScreenModule = module {

    multiplatformViewModel<DailyLimitScreenContract.ViewModel> {
        DailyLimitScreenViewModel(
            viewModelScope = it.component1(),
            dailyLimitManager = get(),
        )
    }
}
