package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.use_case.*

val searchScreenModule = module {

    factory<SearchScreenContract.ProcessInputUseCase> {
        SearchScreenProcessInputUseCase(
            appDataRepository = get()
        )
    }

    factory<SearchScreenContract.LoadRadicalsUseCase> {
        SearchScreenLoadRadicalsUseCase(
            appDataRepository = get()
        )
    }

    factory<SearchScreenContract.SearchByRadicalsUseCase> {
        SearchScreenSearchByRadicalsUseCase(
            appDataRepository = get()
        )
    }

    factory<SearchScreenContract.UpdateEnabledRadicalsUseCase> {
        SearchScreenUpdateEnabledRadicalsUseCase(
            appDataRepository = get()
        )
    }

    factory<SearchScreenContract.LoadMoreWordsUseCase> {
        SearchScreenLoadMoreWordsUseCase(
            appDataRepository = get()
        )
    }

    multiplatformViewModel<SearchScreenContract.ViewModel> {
        SearchViewModel(
            viewModelScope = it.component1(),
            processInputUseCase = get(),
            loadMoreWordsUseCase = get()
        )
    }

}