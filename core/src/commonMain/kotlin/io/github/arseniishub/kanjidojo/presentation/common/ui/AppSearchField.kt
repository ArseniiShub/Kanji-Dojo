package io.github.arseniishub.kanjidojo.presentation.common.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.data.RadicalSearchState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.ui.RadicalSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

/**
 * Search field shared by all screens. The style follows the input field on the
 * Search tab: a surfaceVariant background with large rounded corners, bodyLarge
 * input text, a hint, a "search by radical" button and a clear button on the
 * right.
 *
 * The vertical margins are part of the component; the horizontal insets are
 * provided by the caller (or by the screen container).
 */
@Composable
fun AppSearchField(
    state: TextFieldState,
    hint: String,
    modifier: Modifier = Modifier,
    onClear: () -> Unit = { state.clearText() },
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActionHandler? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isInputFocused = remember { mutableStateOf(false) }
    val color = MaterialTheme.colorScheme.onSurfaceVariant

    val radicalsState = remember {
        mutableStateOf(
            RadicalSearchState(
                radicalsListItems = emptyList(),
                characterListItems = emptyList(),
                isLoading = true,
            ),
        )
    }
    val selectedRadicals = rememberSaveable { mutableStateOf(emptySet<String>()) }
    var radicalsLoaded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    var sheetVisible by rememberSaveable { mutableStateOf(false) }

    // recompute the found characters and the enabled radicals on selection change
    LaunchedEffect(selectedRadicals.value, radicalsLoaded) {
        if (!radicalsLoaded) return@LaunchedEffect
        radicalsState.value = radicalsState.value.copy(isLoading = true)
        val allRadicals = radicalsState.value.radicalsListItems
        // the use cases are resolved on demand so that the field stays
        // renderable in previews where Koin is not started
        val searchByRadicalsUseCase =
            GlobalContext.get().get<SearchScreenContract.SearchByRadicalsUseCase>()
        val searchResult = withContext(Dispatchers.IO) {
            searchByRadicalsUseCase.search(selectedRadicals.value)
        }
        val updateEnabledRadicalsUseCase =
            GlobalContext.get().get<SearchScreenContract.UpdateEnabledRadicalsUseCase>()
        val updatedRadicals = withContext(Dispatchers.IO) {
            updateEnabledRadicalsUseCase.update(allRadicals, selectedRadicals.value)
        }
        radicalsState.value = RadicalSearchState(
            radicalsListItems = updatedRadicals,
            characterListItems = searchResult.listData,
            isLoading = false,
        )
    }

    // the picker lives in a dialog window: the fields are hosted inside
    // clipping containers (collapsible headers, lazy lists) that would cut
    // a bottom sheet anchored to the host layout
    if (sheetVisible) {
        Dialog(
            onDismissRequest = { sheetVisible = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                        .clickable { sheetVisible = false },
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                    ),
                ) {
                    RadicalSearch(
                        state = radicalsState,
                        selectedRadicals = selectedRadicals,
                        onCharacterClick = { character ->
                            state.setTextAndPlaceCursorAtEnd(state.text.toString() + character)
                        },
                    )
                }
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                coroutineScope.launch {
                    // the radicals list is loaded on the first sheet open
                    // to keep screen switching snappy
                    if (!radicalsLoaded) {
                        radicalsState.value = radicalsState.value.copy(isLoading = true)
                        val loadRadicalsUseCase =
                            GlobalContext.get().get<SearchScreenContract.LoadRadicalsUseCase>()
                        val radicals = withContext(Dispatchers.IO) {
                            loadRadicalsUseCase.load()
                        }
                        radicalsState.value = RadicalSearchState(
                            radicalsListItems = radicals,
                            characterListItems = emptyList(),
                            isLoading = false,
                        )
                        radicalsLoaded = true
                    }
                    sheetVisible = true
                }
            },
        ) {
            Text(text = "部")
        }

        Box(modifier = Modifier.weight(1f)) {
            BasicTextField(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isInputFocused.value = it.isFocused },
                lineLimits = TextFieldLineLimits.SingleLine,
                interactionSource = interactionSource,
                cursorBrush = SolidColor(color),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color),
                keyboardOptions = keyboardOptions,
                onKeyboardAction = keyboardActions,
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = !isInputFocused.value && state.text.isEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.titleMedium,
                    color = color.copy(alpha = 0.7f),
                )
            }
        }

        trailingContent?.invoke()

        IconButton(
            onClick = onClear,
        ) {
            Icon(Icons.Default.Close, null)
        }
    }
}

/**
 * An [AppSearchField] bound to an external query value; it keeps the internal
 * [TextFieldState] in sync with [query] in both directions.
 */
@Composable
fun AppSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActionHandler? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val state = rememberTextFieldState(initialText = query)
    val currentQuery by rememberUpdatedState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(currentQuery) {
        if (state.text.toString() != currentQuery) {
            state.setTextAndPlaceCursorAtEnd(currentQuery)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .collect { if (it != currentQuery) currentOnQueryChange(it) }
    }

    AppSearchField(
        state = state,
        hint = hint,
        modifier = modifier,
        onClear = { onQueryChange("") },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        trailingContent = trailingContent,
    )
}
