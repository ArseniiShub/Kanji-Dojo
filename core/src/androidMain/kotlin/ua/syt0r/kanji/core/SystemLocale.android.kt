package ua.syt0r.kanji.core

import androidx.compose.ui.text.intl.Locale

actual fun currentSystemLocale(): Locale = Locale(java.util.Locale.getDefault())
