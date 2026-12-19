package io.github.arseniishub.kanjidojo.presentation.preview.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.about.AboutScreenUI

@Preview
@Composable
private fun Preview() {
    AppTheme {
        AboutScreenUI(
            onUpButtonClick = {},
            openLink = {},
            navigateToCredits = {},
        )
    }
}
