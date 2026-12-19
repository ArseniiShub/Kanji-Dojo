package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DeckDetailsApplyFilterUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DeckDetailsApplySortUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DeckDetailsCreateLetterGroupsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DeckDetailsGetConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DefaultDeckDetailsApplyFilterUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DefaultDeckDetailsApplySortUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DefaultDeckDetailsCreateLetterGroupsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DefaultDeckDetailsGetConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DefaultGetDeckDetailsVisibleDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DefaultSubscribeOnDeckDetailsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DefaultSubscribeOnVocabDeckDetailsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.DefaultUpdateDeckDetailsConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.GetDeckDetailsVisibleDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.SubscribeOnDeckDetailsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.SubscribeOnVocabDeckDetailsDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case.UpdateDeckDetailsConfigurationUseCase

val deckDetailsScreenModule = module {

    multiplatformViewModel<DeckDetailsScreenContract.ViewModel> {
        DeckDetailsViewModel(
            viewModelScope = it.component1(),
            subscribeOnLettersDataUseCase = get(),
            subscribeOnVocabDataUseCase = get(),
            getConfigurationUseCase = get(),
            updateConfigurationUseCase = get(),
            getVisibleDataUseCase = get()
        )
    }

    factory<SubscribeOnDeckDetailsDataUseCase> {
        DefaultSubscribeOnDeckDetailsDataUseCase(
            letterSrsManager = get(),
            appDataRepository = get()
        )
    }

    factory<SubscribeOnVocabDeckDetailsDataUseCase> {
        DefaultSubscribeOnVocabDeckDetailsDataUseCase(
            vocabSrsManager = get(),
            vocabPracticeRepository = get(),
            appDataRepository = get()
        )
    }

    factory<DeckDetailsGetConfigurationUseCase> {
        DefaultDeckDetailsGetConfigurationUseCase(
            repository = get()
        )
    }

    factory<UpdateDeckDetailsConfigurationUseCase> {
        DefaultUpdateDeckDetailsConfigurationUseCase(
            appPreferences = get()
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
            createGroupsUseCase = get()
        )
    }


}