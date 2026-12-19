package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.useCase.LettersDashboardLoadDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.useCase.LettersDashboardUpdateSortUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.useCase.MergeLettersDecksUseCase
import org.koin.dsl.module

val lettersDashboardScreenModule = module {

    factory<LettersDashboardScreenContract.LoadDataUseCase> {
        LettersDashboardLoadDataUseCase(
            srsManager = get(),
            timeUtils = get(),
        )
    }

    factory<LettersDashboardScreenContract.MergeDecksUseCase> {
        MergeLettersDecksUseCase(repository = get())
    }

    factory<LettersDashboardScreenContract.UpdateSortUseCase> {
        LettersDashboardUpdateSortUseCase(
            appPreferences = get(),
            practiceRepository = get(),
        )
    }

    multiplatformViewModel<LettersDashboardScreenContract.ViewModel> {
        LettersDashboardViewModel(
            viewModelScope = it.component1(),
            loadDataUseCase = get(),
            mergeDecksUseCase = get(),
            updateSortUseCase = get(),
            appPreferences = get(),
        )
    }
}
