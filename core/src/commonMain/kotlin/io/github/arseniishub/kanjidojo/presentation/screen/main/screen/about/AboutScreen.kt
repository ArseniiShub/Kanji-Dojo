package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainDestination
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState


@Composable
fun AboutScreen(
    mainNavigationState: MainNavigationState
) {

    val uriHandler = LocalUriHandler.current

    AboutScreenUI(
        onUpButtonClick = { mainNavigationState.navigateBack() },
        openLink = { url ->
            uriHandler.openUri(url)
        },
        navigateToCredits = { mainNavigationState.navigate(MainDestination.Credits) }
    )

}
