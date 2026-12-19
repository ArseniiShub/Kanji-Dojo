package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.DefaultGetVocabPracticeFlashcardDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.DefaultGetVocabPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.DefaultGetVocabPracticeReadingDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.DefaultGetVocabPracticeSummaryItemUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.DefaultGetVocabPracticeWritingDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeFlashcardDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeReadingDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeSummaryItemUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeWritingDataUseCase

val vocabPracticeScreenModule = module {

    factory<GetVocabPracticeFlashcardDataUseCase> {
        DefaultGetVocabPracticeFlashcardDataUseCase(
            vocabCardResolver = get(),
            appDataRepository = get()
        )
    }

    factory<GetVocabPracticeQueueDataUseCase> {
        DefaultGetVocabPracticeQueueDataUseCase(
            srsCardRepository = get()
        )
    }

    factory<GetVocabPracticeSummaryItemUseCase> { DefaultGetVocabPracticeSummaryItemUseCase() }

    factory<GetVocabPracticeReadingDataUseCase> {
        DefaultGetVocabPracticeReadingDataUseCase(
            vocabCardResolver = get(),
            appDataRepository = get()
        )
    }

    factory<GetVocabPracticeWritingDataUseCase> {
        DefaultGetVocabPracticeWritingDataUseCase(
            vocabCardResolver = get(),
            appDataRepository = get()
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
            reviewHistoryRepository = get()
        )
    }

    multiplatformViewModel<VocabPracticeScreenContract.ViewModel> {
        VocabPracticeViewModel(
            viewModelScope = it.component1(),
            practicePreferences = get(),
            getQueueDataUseCase = get(),
            practiceQueue = get { it },
            vocabPracticeRepository = get(),
            vocabCardResolver = get()
        )
    }
}