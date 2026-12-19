package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.general_dashboard

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.general_dashboard.use_case.DefaultSubscribeOnGeneralDashboardScreenDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.general_dashboard.use_case.SubscribeOnGeneralDashboardScreenDataUseCase

val generalDashboardScreenModule = module {

    factory<SubscribeOnGeneralDashboardScreenDataUseCase> {
        DefaultSubscribeOnGeneralDashboardScreenDataUseCase(
            letterSrsManager = get(),
            vocabSrsManager = get(),
            preferencesRepository = get(),
            reviewHistoryRepository = get(),
            timeUtils = get()
        )
    }

    multiplatformViewModel<GeneralDashboardScreenContract.ViewModel> {
        GeneralDashboardViewModel(
            viewModelScope = it.component1(),
            subscribeOnScreenDataUseCase = get()
        )
    }

}