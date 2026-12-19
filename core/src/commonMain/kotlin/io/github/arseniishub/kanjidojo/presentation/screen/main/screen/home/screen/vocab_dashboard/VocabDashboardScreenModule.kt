package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.DefaultMergeVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.DefaultSearchDeckWordsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.DefaultSubscribeOnDashboardVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.DefaultUpdateVocabDecksOrderUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.MergeVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.SearchDeckWordsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.SubscribeOnDashboardVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.UpdateVocabDecksOrderUseCase

val vocabDashboardScreenModule = module {

    multiplatformViewModel<VocabDashboardScreenContract.ViewModel> {
        VocabDashboardViewModel(
            viewModelScope = it.component1(),
            subscribeOnDashboardVocabDecksUseCase = get(),
            mergeVocabDecksUseCase = get(),
            updateDecksOrderUseCase = get(),
            searchDeckWordsUseCase = get(),
            vocabPracticeRepository = get(),
            preferencesRepository = get()
        )
    }

    factory<SubscribeOnDashboardVocabDecksUseCase> {
        DefaultSubscribeOnDashboardVocabDecksUseCase(
            vocabSrsManager = get(),
            timeUtils = get()
        )
    }

    factory<MergeVocabDecksUseCase> {
        DefaultMergeVocabDecksUseCase(
            repository = get()
        )
    }

    factory<UpdateVocabDecksOrderUseCase> {
        DefaultUpdateVocabDecksOrderUseCase(
            appPreferences = get(),
            practiceRepository = get()
        )
    }

    factory<SearchDeckWordsUseCase> {
        DefaultSearchDeckWordsUseCase(
            vocabSrsManager = get(),
            vocabPracticeRepository = get(),
            appDataRepository = get()
        )
    }

}