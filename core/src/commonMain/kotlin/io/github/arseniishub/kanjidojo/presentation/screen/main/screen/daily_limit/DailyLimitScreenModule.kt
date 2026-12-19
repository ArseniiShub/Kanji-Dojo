package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.daily_limit

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel

val dailyLimitScreenModule = module {

    multiplatformViewModel<DailyLimitScreenContract.ViewModel> {
        DailyLimitScreenViewModel(
            viewModelScope = it.component1(),
            dailyLimitManager = get()
        )
    }

}