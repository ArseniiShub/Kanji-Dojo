package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard

import androidx.compose.runtime.Composable
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.DeckDetailsScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.data.DeckPickerScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.data.LetterPracticeScreenConfiguration

@Composable
fun LettersDashboardScreen(
    mainNavigationState: MainNavigationState,
    viewModel: LettersDashboardScreenContract.ViewModel = getMultiplatformViewModel()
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
                    practiceType = practiceType
                )
            )
            mainNavigationState.navigate(destination)
        },
        navigateToDeckPicker = {
            val destination = MainDestination.DeckPicker(DeckPickerScreenConfiguration.Letters)
            mainNavigationState.navigate(destination)
        }
    )

}
