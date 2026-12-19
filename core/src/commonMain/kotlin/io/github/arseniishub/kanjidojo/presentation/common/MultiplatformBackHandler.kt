package io.github.arseniishub.kanjidojo.presentation.common

import androidx.compose.runtime.Composable

@Composable
expect fun MultiplatformBackHandler(onBack: () -> Unit)
