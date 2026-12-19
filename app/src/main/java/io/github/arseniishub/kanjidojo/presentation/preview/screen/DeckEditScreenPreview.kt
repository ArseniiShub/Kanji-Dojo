package io.github.arseniishub.kanjidojo.presentation.preview.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.PreviewKanji
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditItemAction
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditScreenUI
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.LetterDeckEditListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.MutableLetterDeckEditingState


@Composable
private fun BasePreview(
    configuration: DeckEditScreenConfiguration,
    state: ScreenState
) {
    AppTheme {
        DeckEditScreenUI(
            configuration = configuration,
            state = rememberUpdatedState(state),
            navigateBack = {},
            submitSearch = {},
            dismissSearchResult = {},
            onItemClick = {},
            toggleRemoval = {},
            editItem = {},
            saveChanges = {},
            deleteDeck = {},
            onCompleted = {},
            addNewVocabCardClick = {}
        )
    }
}

@Preview
@Composable
private fun CreatePreview() {
    BasePreview(
        configuration = DeckEditScreenConfiguration.LetterDeck.CreateNew,
        state = randomLetterEditState()
    )
}

@Preview
@Composable
private fun EditPreview() {
    BasePreview(
        configuration = DeckEditScreenConfiguration.LetterDeck.Edit("", 1),
        state = randomLetterEditState()
    )
}

@Composable
private fun randomLetterEditState() = remember {
    MutableLetterDeckEditingState(
        title = mutableStateOf(""),
        confirmExit = mutableStateOf(false),
        searching = mutableStateOf(false),
        listState = mutableStateOf(
            value = (1..80).map {
                LetterDeckEditListItem(
                    PreviewKanji.randomKanji(),
                    DeckEditItemAction.Nothing,
                    mutableStateOf(DeckEditItemAction.Nothing)
                )
            }
        ),
        lastSearchResult = mutableStateOf(value = null)
    )
}
