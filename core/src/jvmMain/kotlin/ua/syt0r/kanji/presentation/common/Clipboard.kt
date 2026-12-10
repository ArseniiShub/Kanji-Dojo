package ua.syt0r.kanji.presentation.common

import androidx.compose.ui.platform.ClipEntry
import java.awt.datatransfer.StringSelection

actual fun plainTextClipEntry(text: String): ClipEntry =
    ClipEntry(StringSelection(text))
