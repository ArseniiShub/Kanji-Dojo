package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.DefaultMergeVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.DefaultSearchDeckWordsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.DefaultSubscribeOnDashboardVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.DefaultUpdateVocabDecksOrderUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.MergeVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.SearchDeckWordsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.SubscribeOnDashboardVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.UpdateVocabDecksOrderUseCase
import org.koin.dsl.module

val vocabDashboardScreenModule = module {

    multiplatformViewModel<VocabDashboardScreenContract.ViewModel> {
        VocabDashboardViewModel(
            viewModelScope = it.component1(),
            subscribeOnDashboardVocabDecksUseCase = get(),
            mergeVocabDecksUseCase = get(),
            updateDecksOrderUseCase = get(),
            searchDeckWordsUseCase = get(),
            vocabPracticeRepository = get(),
            preferencesRepository = get(),
        )
    }

    factory<SubscribeOnDashboardVocabDecksUseCase> {
        DefaultSubscribeOnDashboardVocabDecksUseCase(
            vocabSrsManager = get(),
            timeUtils = get(),
        )
    }

    factory<MergeVocabDecksUseCase> {
        DefaultMergeVocabDecksUseCase(
            repository = get(),
        )
    }

    factory<UpdateVocabDecksOrderUseCase> {
        DefaultUpdateVocabDecksOrderUseCase(
            appPreferences = get(),
            practiceRepository = get(),
        )
    }

    factory<SearchDeckWordsUseCase> {
        DefaultSearchDeckWordsUseCase(
            vocabSrsManager = get(),
            vocabPracticeRepository = get(),
            appDataRepository = get(),
        )
    }
}
