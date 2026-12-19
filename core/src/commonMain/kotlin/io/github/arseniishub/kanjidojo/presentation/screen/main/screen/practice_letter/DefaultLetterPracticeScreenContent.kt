package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.toInfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.data.LetterPracticeScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.ui.LetterPracticeScreenUI

object DefaultLetterPracticeScreenContent : LetterPracticeScreenContract.Content {

    @Composable
    override fun invoke(
        configuration: LetterPracticeScreenConfiguration,
        mainNavigationState: MainNavigationState,
        viewModel: LetterPracticeScreenContract.ViewModel
    ) {

        LaunchedEffect(Unit) {
            viewModel.initialize(configuration)
        }

        LetterPracticeScreenUI(
            state = viewModel.state,
            navigateBack = { mainNavigationState.navigateBack() },
            onConfigured = { viewModel.configure() },
            speakKana = { viewModel.speakKana(it) },
            onNextClick = { viewModel.submitAnswer(it) },
            onWordClick = {
                val destination = MainDestination.Info(it.toInfoScreenData())
                mainNavigationState.navigate(destination)
            },
            onSummaryItemCLick = {
                mainNavigationState.navigate(MainDestination.Info(InfoScreenData.Letter(it.letter)))
            },
            finishPractice = { viewModel.finishPractice() },
            onPracticeCompleted = { mainNavigationState.navigateBack() },
        )

    }

}