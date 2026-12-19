package io.github.arseniishub.kanjidojo.presentation.preview.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import io.github.arseniishub.kanjidojo.presentation.common.PaginatableJapaneseWordList
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.PreviewKanji
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.ui.SearchScreenUI

@Composable
private fun GenericPreview(screenState: ScreenState) {
    AppTheme {
        SearchScreenUI(
            state = rememberUpdatedState(screenState),
            onSubmitInput = {},
            onCharacterClick = {},
            onWordClick = {},
            onScrolledToEnd = {},
        )
    }
}

@Preview
@Composable
private fun EmptyStatePreview() {
    GenericPreview(
        screenState = ScreenState(
            isLoading = true,
            characters = emptyList(),
            words = rememberUpdatedState(PaginatableJapaneseWordList(0, emptyList())),
            query = "",
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun LoadedStatePreview() {
    GenericPreview(
        screenState = ScreenState(
            isLoading = false,
            characters = (0 until 10).map { PreviewKanji.randomKanji() },
            words = rememberUpdatedState(
                PaginatableJapaneseWordList(200, PreviewKanji.randomWords(20)),
            ),
            query = "",
        ),
    )
}
