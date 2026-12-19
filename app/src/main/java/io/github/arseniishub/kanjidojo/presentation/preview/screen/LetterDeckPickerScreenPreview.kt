package io.github.arseniishub.kanjidojo.presentation.preview.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.DeckPickerScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.DeckPickerScreenUI
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.data.DeckPickerLetterCategories

@Preview
@Composable
private fun LoadingPreview() {
    ScreenPreview(screenState = ScreenState.Loading)
}

@Preview
@Composable
private fun LoadedPreview() {
    ScreenPreview(screenState = ScreenState.Loaded(DeckPickerLetterCategories))
}

@Composable
private fun ScreenPreview(
    screenState: ScreenState
) {
    AppTheme {
        DeckPickerScreenUI(
            state = rememberUpdatedState(screenState),
            onUpButtonClick = {},
            createEmpty = {},
            onLetterDeckClick = { _, _ -> },
            onVocabDeckClick = { _, _ -> }
        )
    }
}
