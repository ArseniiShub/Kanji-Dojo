package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.core.RefreshableData
import io.github.arseniishub.kanjidojo.core.appData.data.formattedVocabStringReading
import io.github.arseniishub.kanjidojo.core.appData.data.kanaToHiragana
import io.github.arseniishub.kanjidojo.core.userData.database.matchesVocabQuery
import io.github.arseniishub.kanjidojo.presentation.common.CollapsibleContainer
import io.github.arseniishub.kanjidojo.presentation.common.ExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.extraSpacer
import io.github.arseniishub.kanjidojo.presentation.common.rememberCollapsibleContainerState
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.textDp
import io.github.arseniishub.kanjidojo.presentation.common.ui.AppSearchField
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditItemAction
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditItemActionIndicator
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.VocabDeckEditListItem

@Composable
fun VocabDeckEditingUI(
    screenState: ScreenState.VocabDeckEditing,
    extraListSpacerState: ExtraListSpacerState,
    onItemClick: (VocabDeckEditListItem) -> Unit,
    toggleRemoval: (VocabDeckEditListItem) -> Unit,
    editItem: (VocabDeckEditListItem) -> Unit,
) {
    val searchQuery = rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        val list = screenState.list.value

        if (list.isEmpty()) {
            ScreenMessage(
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentSize()
                    .width(200.dp),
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
            modifier = Modifier.fillMaxWidth(),
        ) {
            val softwareKeyboardController = LocalSoftwareKeyboardController.current
            AppSearchField(
                query = searchQuery.value,
                onQueryChange = { searchQuery.value = it },
                hint = resolveString { deckEdit.vocabSearchHint },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActionHandler { softwareKeyboardController?.hide() },
            )
        }

        if (visibleList.value.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = resolveString { deckEdit.vocabSearchEmptyMessage },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(400.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { extraListSpacerState.updateList(it) }
                    .nestedScroll(collapsibleContainerState.nestedScrollConnection),
            ) {
                itemsIndexed(
                    items = visibleList.value,
                    key = { _, item -> item.index },
                ) { _, listItem ->
                    val displayCardData = listItem.resultCardData.value

                    val title: String = formattedVocabStringReading(
                        displayCardData.kanaReading,
                        displayCardData.kanjiReading,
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
                                    onClick = { editItem(listItem) },
                                ) {
                                    Icon(Icons.Default.Edit, null)
                                }
                                IconButton(
                                    onClick = { toggleRemoval(listItem) },
                                ) {
                                    Icon(buttonIcon, null)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onItemClick(listItem) },
                    )
                }

                extraListSpacerState.extraSpacer(this)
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
        text = resolveString { deckEdit.vocabDetailsEmptyMessage(INLINE_ICON_ID) },
        inlineContent = mapOf(
            INLINE_ICON_ID to InlineTextContent(
                Placeholder(
                    INLINE_ICON_SIZE_VALUE.textDp,
                    INLINE_ICON_SIZE_VALUE.textDp,
                    PlaceholderVerticalAlign.TextCenter,
                ),
                children = {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            ),
        ),
        modifier = modifier,
        textAlign = TextAlign.Center,
    )
}

private const val INLINE_ICON_ID = "icon"
private const val INLINE_ICON_SIZE_VALUE = 18
