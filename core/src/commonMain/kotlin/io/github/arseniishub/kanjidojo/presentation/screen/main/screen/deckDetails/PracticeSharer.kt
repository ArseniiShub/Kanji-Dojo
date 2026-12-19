package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable

interface PracticeSharer {
    fun share(data: String)
}

@Composable
expect fun rememberPracticeSharer(snackbarHostState: SnackbarHostState): PracticeSharer
