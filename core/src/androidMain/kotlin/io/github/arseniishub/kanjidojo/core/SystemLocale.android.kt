package io.github.arseniishub.kanjidojo.core

import androidx.compose.ui.text.intl.Locale

actual fun currentSystemLocale(): Locale = Locale(java.util.Locale.getDefault())
