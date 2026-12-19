package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.DefaultGetLetterPracticeConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.DefaultGetLetterPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.DefaultGetLetterPracticeQueueItemDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.DefaultGetLetterPracticeReviewStateUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.DefaultUpdateLetterPracticeConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.GetLetterPracticeConfigurationUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.GetLetterPracticeQueueDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.GetLetterPracticeQueueItemDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.GetLetterPracticeReviewStateUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.UpdateLetterPracticeConfigurationUseCase
import org.koin.core.qualifier.named
import org.koin.dsl.module

val letterPracticeScreenModule = module {

    factory<GetLetterPracticeConfigurationUseCase> {
        DefaultGetLetterPracticeConfigurationUseCase(
            practicePreferences = get(),
            srsCardRepository = get(),
        )
    }

    factory<UpdateLetterPracticeConfigurationUseCase> {
        DefaultUpdateLetterPracticeConfigurationUseCase(
            practicePreferences = get(),
        )
    }

    factory<GetLetterPracticeQueueDataUseCase> {
        DefaultGetLetterPracticeQueueDataUseCase(
            practicePreferences = get(),
            srsCardRepository = get(),
            configurationUpdateScope = it.component1(),
        )
    }

    factory<GetLetterPracticeQueueItemDataUseCase> {
        DefaultGetLetterPracticeQueueItemDataUseCase(
            appDataRepository = get(),
        )
    }

    factory<GetLetterPracticeReviewStateUseCase> {
        DefaultGetLetterPracticeReviewStateUseCase(
            characterWriterCoroutineScope = it.component1(),
        )
    }

    factory<LetterPracticeQueue>(named<LetterPracticeScreenContract>()) {
        DefaultLetterPracticeQueue(
            coroutineScope = it.component1(),
            timeUtils = get(),
            srsCardRepository = get(),
            srsScheduler = get(),
            getQueueItemDataUseCase = get(),
            reviewHistoryRepository = get(),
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
            kanaTtsManager = get(),
        )
    }

    single<LetterPracticeScreenContract.Content> { DefaultLetterPracticeScreenContent }
}
