package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DeckDetailsApplyFilterUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DeckDetailsApplySortUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DeckDetailsCreateLetterGroupsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DeckDetailsGetConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DefaultDeckDetailsApplyFilterUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DefaultDeckDetailsApplySortUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DefaultDeckDetailsCreateLetterGroupsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DefaultDeckDetailsGetConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DefaultGetDeckDetailsVisibleDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DefaultSubscribeOnDeckDetailsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DefaultSubscribeOnVocabDeckDetailsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.DefaultUpdateDeckDetailsConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.GetDeckDetailsVisibleDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.SubscribeOnDeckDetailsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.SubscribeOnVocabDeckDetailsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase.UpdateDeckDetailsConfigurationUseCase
import org.koin.dsl.module

val deckDetailsScreenModule = module {

    multiplatformViewModel<DeckDetailsScreenContract.ViewModel> {
        DeckDetailsViewModel(
            viewModelScope = it.component1(),
            subscribeOnLettersDataUseCase = get(),
            subscribeOnVocabDataUseCase = get(),
            getConfigurationUseCase = get(),
            updateConfigurationUseCase = get(),
            getVisibleDataUseCase = get(),
        )
    }

    factory<SubscribeOnDeckDetailsDataUseCase> {
        DefaultSubscribeOnDeckDetailsDataUseCase(
            letterSrsManager = get(),
            appDataRepository = get(),
        )
    }

    factory<SubscribeOnVocabDeckDetailsDataUseCase> {
        DefaultSubscribeOnVocabDeckDetailsDataUseCase(
            vocabSrsManager = get(),
            vocabPracticeRepository = get(),
            appDataRepository = get(),
        )
    }

    factory<DeckDetailsGetConfigurationUseCase> {
        DefaultDeckDetailsGetConfigurationUseCase(
            repository = get(),
        )
    }

    factory<UpdateDeckDetailsConfigurationUseCase> {
        DefaultUpdateDeckDetailsConfigurationUseCase(
            appPreferences = get(),
        )
    }

    factory<DeckDetailsCreateLetterGroupsUseCase> {
        DefaultDeckDetailsCreateLetterGroupsUseCase()
    }

    factory<DeckDetailsApplyFilterUseCase> {
        DefaultDeckDetailsApplyFilterUseCase()
    }

    factory<DeckDetailsApplySortUseCase> {
        DefaultDeckDetailsApplySortUseCase()
    }

    factory<GetDeckDetailsVisibleDataUseCase> {
        DefaultGetDeckDetailsVisibleDataUseCase(
            applyFilterUseCase = get(),
            applySortUseCase = get(),
            createGroupsUseCase = get(),
        )
    }
}
