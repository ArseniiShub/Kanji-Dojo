package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.DefaultGetVocabPracticeFlashcardDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.DefaultGetVocabPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.DefaultGetVocabPracticeReadingDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.DefaultGetVocabPracticeSummaryItemUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.DefaultGetVocabPracticeWritingDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.GetVocabPracticeFlashcardDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.GetVocabPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.GetVocabPracticeReadingDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.GetVocabPracticeSummaryItemUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.useCase.GetVocabPracticeWritingDataUseCase
import org.koin.dsl.module

val vocabPracticeScreenModule = module {

    factory<GetVocabPracticeFlashcardDataUseCase> {
        DefaultGetVocabPracticeFlashcardDataUseCase(
            vocabCardResolver = get(),
            appDataRepository = get(),
        )
    }

    factory<GetVocabPracticeQueueDataUseCase> {
        DefaultGetVocabPracticeQueueDataUseCase(
            srsCardRepository = get(),
        )
    }

    factory<GetVocabPracticeSummaryItemUseCase> { DefaultGetVocabPracticeSummaryItemUseCase() }

    factory<GetVocabPracticeReadingDataUseCase> {
        DefaultGetVocabPracticeReadingDataUseCase(
            vocabCardResolver = get(),
            appDataRepository = get(),
        )
    }

    factory<GetVocabPracticeWritingDataUseCase> {
        DefaultGetVocabPracticeWritingDataUseCase(
            vocabCardResolver = get(),
            appDataRepository = get(),
        )
    }

    factory<VocabPracticeQueue> {
        DefaultVocabPracticeQueue(
            coroutineScope = it.component1(),
            timeUtils = get(),
            srsCardRepository = get(),
            srsScheduler = get(),
            getFlashcardReviewStateUseCase = get(),
            getReadingReviewStateUseCase = get(),
            getWritingReviewStateUseCase = get(),
            getSummaryItemUseCase = get(),
            reviewHistoryRepository = get(),
        )
    }

    multiplatformViewModel<VocabPracticeScreenContract.ViewModel> {
        VocabPracticeViewModel(
            viewModelScope = it.component1(),
            practicePreferences = get(),
            getQueueDataUseCase = get(),
            practiceQueue = get { it },
            vocabPracticeRepository = get(),
            vocabCardResolver = get(),
        )
    }
}
