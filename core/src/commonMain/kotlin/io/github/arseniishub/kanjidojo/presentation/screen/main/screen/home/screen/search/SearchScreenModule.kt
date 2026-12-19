package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.useCase.SearchScreenLoadMoreWordsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.useCase.SearchScreenLoadRadicalsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.useCase.SearchScreenProcessInputUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.useCase.SearchScreenSearchByRadicalsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.useCase.SearchScreenUpdateEnabledRadicalsUseCase
import org.koin.dsl.module

val searchScreenModule = module {

    factory<SearchScreenContract.ProcessInputUseCase> {
        SearchScreenProcessInputUseCase(
            appDataRepository = get(),
        )
    }

    factory<SearchScreenContract.LoadRadicalsUseCase> {
        SearchScreenLoadRadicalsUseCase(
            appDataRepository = get(),
        )
    }

    factory<SearchScreenContract.SearchByRadicalsUseCase> {
        SearchScreenSearchByRadicalsUseCase(
            appDataRepository = get(),
        )
    }

    factory<SearchScreenContract.UpdateEnabledRadicalsUseCase> {
        SearchScreenUpdateEnabledRadicalsUseCase(
            appDataRepository = get(),
        )
    }

    factory<SearchScreenContract.LoadMoreWordsUseCase> {
        SearchScreenLoadMoreWordsUseCase(
            appDataRepository = get(),
        )
    }

    multiplatformViewModel<SearchScreenContract.ViewModel> {
        SearchViewModel(
            viewModelScope = it.component1(),
            processInputUseCase = get(),
            loadMoreWordsUseCase = get(),
        )
    }
}
