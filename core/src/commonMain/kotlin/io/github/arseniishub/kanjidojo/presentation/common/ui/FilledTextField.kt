package io.github.arseniishub.kanjidojo.presentation.common.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collect

@Composable
fun FilledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    hintContent: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActionHandler? = null,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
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

    FilledTextFieldDecorations(
        isEmpty = rememberUpdatedState(value.isEmpty()),
        modifier = modifier,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        hintContent = hintContent,
    ) { isInputFocused ->
        BasicTextField(
            state = state,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = keyboardActions,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isInputFocused.value = it.isFocused },
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(color),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color),
        )
    }
}

@Composable
private fun FilledTextFieldDecorations(
    isEmpty: State<Boolean>,
    modifier: Modifier,
    leadingContent: (@Composable () -> Unit)?,
    trailingContent: (@Composable () -> Unit)?,
    hintContent: (@Composable () -> Unit)?,
    content: @Composable (isInputFocused: MutableState<Boolean>) -> Unit,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 16.dp, horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent?.invoke()

        val isInputFocused = remember { mutableStateOf(false) }
        val isHintVisible = remember { derivedStateOf { isEmpty.value && !isInputFocused.value } }

        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            CompositionLocalProvider(
                LocalTextSelectionColors provides TextSelectionColors(
                    handleColor = MaterialTheme.colorScheme.onSurface,
                    backgroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                ),
            ) {
                content(isInputFocused)
            }

            hintContent?.let {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isHintVisible.value,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    it.invoke()
                }
            }
        }

        trailingContent?.invoke()
    }
}
