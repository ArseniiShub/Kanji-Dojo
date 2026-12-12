package ua.syt0r.kanji.presentation.screen.main.screen.deck_edit.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collect
import ua.syt0r.kanji.core.RefreshableData
import ua.syt0r.kanji.core.app_data.data.formattedVocabStringReading
import ua.syt0r.kanji.core.app_data.data.kanaToHiragana
import ua.syt0r.kanji.core.user_data.database.matchesVocabQuery
import ua.syt0r.kanji.presentation.common.CollapsibleContainer
import ua.syt0r.kanji.presentation.common.ExtraListSpacerState
import ua.syt0r.kanji.presentation.common.ExtraSpacer
import ua.syt0r.kanji.presentation.common.rememberCollapsibleContainerState
import ua.syt0r.kanji.presentation.common.resources.string.resolveString
import ua.syt0r.kanji.presentation.common.textDp
import ua.syt0r.kanji.presentation.screen.main.screen.deck_edit.DeckEditItemAction
import ua.syt0r.kanji.presentation.screen.main.screen.deck_edit.DeckEditItemActionIndicator
import ua.syt0r.kanji.presentation.screen.main.screen.deck_edit.DeckEditScreenContract.ScreenState
import ua.syt0r.kanji.presentation.screen.main.screen.deck_edit.VocabDeckEditListItem

@Composable
fun VocabDeckEditingUI(
    screenState: ScreenState.VocabDeckEditing,
    extraListSpacerState: ExtraListSpacerState,
    onItemClick: (VocabDeckEditListItem) -> Unit,
    toggleRemoval: (VocabDeckEditListItem) -> Unit,
    editItem: (VocabDeckEditListItem) -> Unit
) {

    val searchQuery = rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {

        val list = screenState.list.value

        if (list.isEmpty()) {
            ScreenMessage(
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentSize()
                    .width(200.dp)
            )
            return@Column
        }

        val visibleList = derivedStateOf {
            val query = searchQuery.value.trim()
            if (query.isEmpty()) {
                list
            } else {
                list.filter { it.matchesQuery(query.kanaToHiragana()) }
            }
        }

        val collapsibleContainerState = rememberCollapsibleContainerState()

        CollapsibleContainer(
            state = collapsibleContainerState,
            modifier = Modifier.fillMaxWidth()
        ) {
            VocabSearchField(
                query = searchQuery.value,
                onQueryChange = { searchQuery.value = it },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (visibleList.value.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = resolveString { deckEdit.vocabSearchEmptyMessage },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(400.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { extraListSpacerState.updateList(it) }
                    .nestedScroll(collapsibleContainerState.nestedScrollConnection)
            ) {

                itemsIndexed(
                    items = visibleList.value,
                    key = { _, it -> it.index }
                ) { _, listItem ->
                    val displayCardData = listItem.resultCardData.value

                    val title: String = formattedVocabStringReading(
                        displayCardData.kanaReading,
                        displayCardData.kanjiReading
                    )
                    val subtitle = listItem.meaning.collectAsState()
                    val buttonIcon: ImageVector = when (listItem.action.value) {
                        DeckEditItemAction.Nothing -> {
                            Icons.Default.Delete
                        }

                        DeckEditItemAction.Add -> {
                            Icons.Default.Delete
                        }

                        DeckEditItemAction.Remove -> {
                            Icons.AutoMirrored.Filled.Redo
                        }
                    }

                    ListItem(
                        leadingContent = { DeckEditItemActionIndicator(listItem.action) },
                        content = { Text(title) },
                        supportingContent = {
                            Crossfade(subtitle.value) {
                                val text = when (it) {
                                    is RefreshableData.Loaded<String> -> it.value
                                    is RefreshableData.Loading<*> -> ""
                                }
                                Text(text)
                            }
                        },
                        trailingContent = {
                            Row {
                                IconButton(
                                    onClick = { editItem(listItem) }
                                ) {
                                    Icon(Icons.Default.Edit, null)
                                }
                                IconButton(
                                    onClick = { toggleRemoval(listItem) }
                                ) {
                                    Icon(buttonIcon, null)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onItemClick(listItem) }
                    )

                }

                extraListSpacerState.ExtraSpacer(this)

            }
        }

    }

}

@Composable
private fun VocabSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val interactionSource = remember { MutableInteractionSource() }

    // Two-way sync between the TextFieldState and the external value.
    val queryState = rememberTextFieldState(initialText = query)
    val currentQuery by rememberUpdatedState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(currentQuery) {
        if (queryState.text.toString() != currentQuery) {
            queryState.setTextAndPlaceCursorAtEnd(currentQuery)
        }
    }
    LaunchedEffect(queryState) {
        snapshotFlow { queryState.text.toString() }
            .collect { if (it != currentQuery) currentOnQueryChange(it) }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        IconButton(
            onClick = { onQueryChange("") }
        ) {
            Icon(Icons.Default.Close, null)
        }

        Box(modifier = Modifier.weight(1f)) {

            var isInputFocused by remember { mutableStateOf(false) }

            BasicTextField(
                state = queryState,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isInputFocused = it.isFocused },
                lineLimits = TextFieldLineLimits.SingleLine,
                interactionSource = interactionSource,
                cursorBrush = SolidColor(color),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = KeyboardActionHandler { softwareKeyboardController?.hide() }
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = !isInputFocused && query.isEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    text = resolveString { deckEdit.vocabSearchHint },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

        }

    }

}

private fun VocabDeckEditListItem.matchesQuery(query: String): Boolean {
    val cardData = resultCardData.value
    // The query arrives kana-normalized, so the stored reading is normalized the same way
    return cardData.matchesVocabQuery(query) ||
        (meaning.value as? RefreshableData.Loaded<String>)
            ?.value
            ?.contains(query, ignoreCase = true) == true
}

@Composable
private fun ScreenMessage(modifier: Modifier) {
    Text(
        text = resolveString { deckEdit.vocabDetailsEmptyMessage(InlineIconId) },
        inlineContent = mapOf(
            InlineIconId to InlineTextContent(
                Placeholder(
                    InlineIconSizeValue.textDp,
                    InlineIconSizeValue.textDp,
                    PlaceholderVerticalAlign.TextCenter
                ),
                children = {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        ),
        modifier = modifier,
        textAlign = TextAlign.Center
    )
}

private const val InlineIconId = "icon"
private const val InlineIconSizeValue = 18
