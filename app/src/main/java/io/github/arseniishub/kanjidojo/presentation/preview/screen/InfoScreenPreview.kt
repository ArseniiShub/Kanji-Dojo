package io.github.arseniishub.kanjidojo.presentation.preview.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenUI


@Preview
@Composable
private fun Preview(
    state: ScreenState = ScreenState.Loading
) {

    AppTheme {
        InfoScreenUI(
            state = rememberUpdatedState(state),
            onUpButtonClick = {},
            onLetterClick = {},
            onWordClick = {},
            onDeckEntryMakeDue = {}
        )
    }

}

@Preview
@Composable
private fun NoDataPreview() {
    Preview(ScreenState.NoData(InfoScreenData.Letter("A")))
}
