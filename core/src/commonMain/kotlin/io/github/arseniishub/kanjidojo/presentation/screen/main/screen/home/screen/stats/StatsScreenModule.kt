package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.use_case.DefaultSubscribeOnStatsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.use_case.SubscribeOnStatsDataUseCase

val statsScreenModule = module {

    multiplatformViewModel<StatsScreenContract.ViewModel> {
        StatsViewModel(
            viewModelScope = it.component1(),
            subscribeOnStatsDataUseCase = get()
        )
    }

    factory<SubscribeOnStatsDataUseCase> {
        DefaultSubscribeOnStatsDataUseCase(
            letterSrsManager = get(),
            reviewHistoryRepository = get(),
            timeUtils = get(),
            appPreferences = get()
        )
    }

}