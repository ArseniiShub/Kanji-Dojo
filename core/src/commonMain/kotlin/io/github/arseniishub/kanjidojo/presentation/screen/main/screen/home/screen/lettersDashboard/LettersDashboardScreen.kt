package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard

import androidx.compose.runtime.Composable
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.DeckPickerScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeScreenConfiguration

@Composable
fun LettersDashboardScreen(
    mainNavigationState: MainNavigationState,
    viewModel: LettersDashboardScreenContract.ViewModel = getMultiplatformViewModel(),
) {
    LettersDashboardScreenUI(
        state = viewModel.state,
        mergeDecks = { viewModel.mergeDecks(it) },
        sortDecks = { viewModel.sortDecks(it) },
        navigateToDeckDetails = {
            val configuration = DeckDetailsScreenConfiguration.LetterDeck(it.deckId)
            mainNavigationState.navigate(MainDestination.DeckDetails(configuration))
        },
        navigateToDeckEdit = {
            val configuration = DeckEditScreenConfiguration.LetterDeck.Edit(it.title, it.deckId)
            mainNavigationState.navigate(MainDestination.DeckEdit(configuration))
        },
        startQuickPractice = { item, practiceType, letters ->
            val destination: MainDestination.LetterPractice = MainDestination.LetterPractice(
                configuration = LetterPracticeScreenConfiguration(
                    cards = letters.map { LetterPracticeScreenConfiguration.Card(it, item.deckId) },
                    practiceType = practiceType,
                ),
            )
            mainNavigationState.navigate(destination)
        },
        navigateToDeckPicker = {
            val destination = MainDestination.DeckPicker(DeckPickerScreenConfiguration.Letters)
            mainNavigationState.navigate(destination)
        },
    )
}
