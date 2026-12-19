package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.DefaultDeleteDeckUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.DefaultLoadDeckEditLetterDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.DefaultLoadDeckEditVocabDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.DefaultSaveDeckUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.DefaultSearchValidCharactersUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.DeleteDeckUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.LoadDeckEditLetterDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.LoadDeckEditVocabDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.SaveDeckUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase.SearchValidCharactersUseCase
import org.koin.dsl.module

val deckEditScreenModule = module {

    factory<LoadDeckEditLetterDataUseCase> {
        DefaultLoadDeckEditLetterDataUseCase(
            letterPracticeRepository = get(),
            appDataRepository = get(),
        )
    }

    factory<LoadDeckEditVocabDataUseCase> {
        DefaultLoadDeckEditVocabDataUseCase(
            practiceRepository = get(),
            appDataRepository = get(),
            vocabCardResolver = get(),
        )
    }

    factory<SearchValidCharactersUseCase> {
        DefaultSearchValidCharactersUseCase(
            appDataRepository = get(),
        )
    }

    factory<SaveDeckUseCase> {
        DefaultSaveDeckUseCase(
            letterPracticeRepository = get(),
            vocabPracticeRepository = get(),
        )
    }

    factory<DeleteDeckUseCase> {
        DefaultDeleteDeckUseCase(
            letterPracticeRepository = get(),
            vocabPracticeRepository = get(),
        )
    }

    multiplatformViewModel<DeckEditScreenContract.ViewModel> {
        DeckEditViewModel(
            viewModelScope = it.component1(),
            loadDeckEditLetterDataUseCase = get(),
            loadDeckEditVocabDataUseCase = get(),
            searchValidCharactersUseCase = get(),
            saveDeckUseCase = get(),
            deleteDeckUseCase = get(),
        )
    }
}
