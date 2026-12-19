package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.useCase.DefaultSubscribeOnGeneralDashboardScreenDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.useCase.SubscribeOnGeneralDashboardScreenDataUseCase
import org.koin.dsl.module

val generalDashboardScreenModule = module {

    factory<SubscribeOnGeneralDashboardScreenDataUseCase> {
        DefaultSubscribeOnGeneralDashboardScreenDataUseCase(
            letterSrsManager = get(),
            vocabSrsManager = get(),
            preferencesRepository = get(),
            reviewHistoryRepository = get(),
            timeUtils = get(),
        )
    }

    multiplatformViewModel<GeneralDashboardScreenContract.ViewModel> {
        GeneralDashboardViewModel(
            viewModelScope = it.component1(),
            subscribeOnScreenDataUseCase = get(),
        )
    }
}
