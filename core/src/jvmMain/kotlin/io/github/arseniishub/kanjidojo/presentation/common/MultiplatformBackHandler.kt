package io.github.arseniishub.kanjidojo.presentation.common

import androidx.compose.runtime.Composable

@Composable
actual fun MultiplatformBackHandler(onBack: () -> Unit) {
    // Desktop has no back navigation.
}
