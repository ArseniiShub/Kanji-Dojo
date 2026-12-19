package io.github.arseniishub.kanjidojo.presentation.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

private val urlSpanBuilder: (Color) -> SpanStyle = {
    SpanStyle(color = it, fontWeight = FontWeight.Bold)
}

fun AnnotatedString.Builder.withClickableUrl(
    url: String,
    color: Color,
    block: AnnotatedString.Builder.() -> Unit
) {
    withLink(LinkAnnotation.Url(url)) {
        withStyle(urlSpanBuilder(color), block)
    }
}