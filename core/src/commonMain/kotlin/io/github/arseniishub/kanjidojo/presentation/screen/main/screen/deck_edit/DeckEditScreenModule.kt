package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.DefaultDeleteDeckUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.DefaultLoadDeckEditLetterDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.DefaultLoadDeckEditVocabDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.DefaultSaveDeckUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.DefaultSearchValidCharactersUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.DeleteDeckUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.LoadDeckEditLetterDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.LoadDeckEditVocabDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.SaveDeckUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.use_case.SearchValidCharactersUseCase

val deckEditScreenModule = module {

    factory<LoadDeckEditLetterDataUseCase> {
        DefaultLoadDeckEditLetterDataUseCase(
            letterPracticeRepository = get(),
            appDataRepository = get()
        )
    }

    factory<LoadDeckEditVocabDataUseCase> {
        DefaultLoadDeckEditVocabDataUseCase(
            practiceRepository = get(),
            appDataRepository = get(),
            vocabCardResolver = get()
        )
    }

    factory<SearchValidCharactersUseCase> {
        DefaultSearchValidCharactersUseCase(
            appDataRepository = get()
        )
    }

    factory<SaveDeckUseCase> {
        DefaultSaveDeckUseCase(
            letterPracticeRepository = get(),
            vocabPracticeRepository = get()
        )
    }

    factory<DeleteDeckUseCase> {
        DefaultDeleteDeckUseCase(
            letterPracticeRepository = get(),
            vocabPracticeRepository = get()
        )
    }

    multiplatformViewModel<DeckEditScreenContract.ViewModel> {
        DeckEditViewModel(
            viewModelScope = it.component1(),
            loadDeckEditLetterDataUseCase = get(),
            loadDeckEditVocabDataUseCase = get(),
            searchValidCharactersUseCase = get(),
            saveDeckUseCase = get(),
            deleteDeckUseCase = get()
        )
    }

}