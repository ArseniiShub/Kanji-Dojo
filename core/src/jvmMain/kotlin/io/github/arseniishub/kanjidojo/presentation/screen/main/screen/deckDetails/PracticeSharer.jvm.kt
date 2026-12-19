package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboard
import io.github.arseniishub.kanjidojo.presentation.common.plainTextClipEntry
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import kotlinx.coroutines.launch

@Composable
actual fun rememberPracticeSharer(snackbarHostState: SnackbarHostState): PracticeSharer {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val copyMessage = resolveString { deckDetails.shareLetterDeckClipboardMessage }
    return remember {
        object : PracticeSharer {
            override fun share(data: String) {
                scope.launch {
                    clipboard.setClipEntry(plainTextClipEntry(data))
                    snackbarHostState.showSnackbar(
                        message = copyMessage,
                        withDismissAction = true,
                    )
                }
            }
        }
    }
}
