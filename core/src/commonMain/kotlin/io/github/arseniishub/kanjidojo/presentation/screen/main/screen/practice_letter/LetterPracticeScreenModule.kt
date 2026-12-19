package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter

import org.koin.core.qualifier.named
import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.DefaultGetLetterPracticeConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.DefaultGetLetterPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.DefaultGetLetterPracticeQueueItemDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.DefaultGetLetterPracticeReviewStateUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.DefaultUpdateLetterPracticeConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.GetLetterPracticeConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.GetLetterPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.GetLetterPracticeQueueItemDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.GetLetterPracticeReviewStateUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.use_case.UpdateLetterPracticeConfigurationUseCase

val letterPracticeScreenModule = module {

    factory<GetLetterPracticeConfigurationUseCase> {
        DefaultGetLetterPracticeConfigurationUseCase(
            practicePreferences = get(),
            srsCardRepository = get()
        )
    }

    factory<UpdateLetterPracticeConfigurationUseCase> {
        DefaultUpdateLetterPracticeConfigurationUseCase(
            practicePreferences = get()
        )
    }

    factory<GetLetterPracticeQueueDataUseCase> {
        DefaultGetLetterPracticeQueueDataUseCase(
            practicePreferences = get(),
            srsCardRepository = get(),
            configurationUpdateScope = it.component1()
        )
    }

    factory<GetLetterPracticeQueueItemDataUseCase> {
        DefaultGetLetterPracticeQueueItemDataUseCase(
            appDataRepository = get()
        )
    }

    factory<GetLetterPracticeReviewStateUseCase> {
        DefaultGetLetterPracticeReviewStateUseCase(
            characterWriterCoroutineScope = it.component1()
        )
    }

    factory<LetterPracticeQueue>(named<LetterPracticeScreenContract>()) {
        DefaultLetterPracticeQueue(
            coroutineScope = it.component1(),
            timeUtils = get(),
            srsCardRepository = get(),
            srsScheduler = get(),
            getQueueItemDataUseCase = get(),
            reviewHistoryRepository = get()
        )
    }

    multiplatformViewModel<LetterPracticeScreenContract.ViewModel> {
        LetterPracticeViewModel(
            viewModelScope = it.component1(),
            getConfigurationUseCase = get(),
            updateConfigurationUseCase = get(),
            getQueueDataUseCase = get { it },
            practiceQueue = get(named<LetterPracticeScreenContract>()) { it },
            getReviewStateUseCase = get { it },
            kanaTtsManager = get()
        )
    }

    single<LetterPracticeScreenContract.Content> { DefaultLetterPracticeScreenContent }

}