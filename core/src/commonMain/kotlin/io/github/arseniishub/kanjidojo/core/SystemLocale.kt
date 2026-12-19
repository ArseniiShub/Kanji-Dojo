package io.github.arseniishub.kanjidojo.core

import androidx.compose.ui.text.intl.Locale

/**
 * One-shot read of the system locale; replaces the deprecated Locale.current,
 * which is no longer backed by snapshot state.
 */
expect fun currentSystemLocale(): Locale
