package io.github.arseniishub.kanjidojo.presentation.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import io.github.arseniishub.kanjidojo.presentation.common.theme.Dimens
import kotlinx.coroutines.flow.collect

private val PlaceholderOffset = Dimens.SpacingTiny

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    readOnly: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    placeholderText: String? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    disabledColor: Color = textColor.copy(alpha = 0.38f),
    trailingContent: @Composable (() -> Unit)? = null,
    decorationPaddings: PaddingValues = PaddingValues(
        horizontal = Dimens.ContentPadding,
        vertical = Dimens.SpacingMid,
    ),
    modifier: Modifier = Modifier,
) {
    val inputTextStyle = textStyle.copyCentered().copy(
        color = if (readOnly) disabledColor else textColor,
    )

    // Keep the TextFieldState in sync with the controlled value/onValueChange in both directions.
    val state = rememberTextFieldState(initialText = value)
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    LaunchedEffect(currentValue) {
        if (state.text.toString() != currentValue) {
            state.setTextAndPlaceCursorAtEnd(currentValue)
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .collect { text ->
                if (text != currentValue) currentOnValueChange(text)
            }
    }

    val lineLimits = if (maxLines == Int.MAX_VALUE) {
        TextFieldLineLimits.Default
    } else {
        TextFieldLineLimits.MultiLine(maxHeightInLines = maxLines.coerceAtLeast(1))
    }

    BasicTextField(
        state = state,
        readOnly = readOnly,
        lineLimits = lineLimits,
        decorator = TextFieldDecorator { content ->

            val showPlaceholder = state.text.isEmpty() && placeholderText != null

            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f)
                        .padding(decorationPaddings)
                        .let { if (showPlaceholder) it.offset(-PlaceholderOffset) else it },
                ) {
                    if (showPlaceholder) {
                        Text(
                            text = placeholderText,
                            style = inputTextStyle.copy(color = disabledColor),
                            modifier = Modifier.offset(PlaceholderOffset),
                        )
                    }
                    content()
                }

                trailingContent?.let { Box { it() } }
            }
        },
        textStyle = inputTextStyle,
        cursorBrush = SolidColor(inputTextStyle.color),
        modifier = modifier,
    )
}
