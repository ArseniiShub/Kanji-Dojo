package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.useCase.DefaultSubscribeOnStatsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.useCase.SubscribeOnStatsDataUseCase
import org.koin.dsl.module

val statsScreenModule = module {

    multiplatformViewModel<StatsScreenContract.ViewModel> {
        StatsViewModel(
            viewModelScope = it.component1(),
            subscribeOnStatsDataUseCase = get(),
        )
    }

    factory<SubscribeOnStatsDataUseCase> {
        DefaultSubscribeOnStatsDataUseCase(
            letterSrsManager = get(),
            reviewHistoryRepository = get(),
            timeUtils = get(),
            appPreferences = get(),
        )
    }
}
