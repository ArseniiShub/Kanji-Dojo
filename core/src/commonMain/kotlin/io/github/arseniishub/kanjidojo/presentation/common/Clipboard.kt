package io.github.arseniishub.kanjidojo.presentation.common

import androidx.compose.ui.platform.ClipEntry

/**
 * The common [androidx.compose.ui.platform.Clipboard] API has no cross-platform plain-text
 * factory for [ClipEntry], so each platform source set wraps its native clip representation
 * (Android's ClipData / AWT's Transferable) here.
 */
expect fun plainTextClipEntry(text: String): ClipEntry
