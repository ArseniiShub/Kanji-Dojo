package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.useCase.InfoLoadLetterStateUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.useCase.InfoLoadVocabStateUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.useCase.InfoMakeDeckEntryDueUseCase
import org.koin.dsl.module

val infoScreenModule = module {

    factory<InfoScreenContract.LoadLetterStateUseCase> {
        InfoLoadLetterStateUseCase(
            appDataRepository = get(),
            characterClassifier = get(),
        )
    }

    factory<InfoScreenContract.LoadVocabStateUseCase> {
        InfoLoadVocabStateUseCase(
            appDataRepository = get(),
            vocabPracticeRepository = get(),
            srsCardRepository = get(),
            vocabSrsManager = get(),
            appPreferences = get(),
        )
    }

    factory<InfoScreenContract.MakeDeckEntryDueUseCase> {
        InfoMakeDeckEntryDueUseCase(
            appPreferences = get(),
            makeSrsCardDueUseCase = get(),
        )
    }

    multiplatformViewModel<InfoScreenContract.ViewModel> {
        InfoScreenViewModel(
            viewModelScope = it.component1(),
            screenData = it.component2(),
            loadLetterStateUseCase = get(),
            loadVocabStateUseCase = get(),
            makeDeckEntryDueUseCase = get(),
        )
    }
}
