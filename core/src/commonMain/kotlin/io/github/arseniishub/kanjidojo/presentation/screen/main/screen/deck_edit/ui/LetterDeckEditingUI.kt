package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arseniishub.kanjidojo.presentation.common.CollapsibleContainer
import io.github.arseniishub.kanjidojo.presentation.common.ExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.rememberCollapsibleContainerState
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.StringResolveScope
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.ui.AppSearchField
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditItemActionIndicator
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditingMode
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.DeckEditingModeSelector
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.LetterDeckEditListItem


@Composable
fun LetterDeckEditingUI(
    screenState: ScreenState.LetterDeckEditing,
    extraListSpacerState: ExtraListSpacerState,
    submitSearch: (String) -> Unit,
    onItemClick: (DeckEditListItem) -> Unit,
    toggleRemoval: (DeckEditListItem) -> Unit,
) {

    val deckEditingMode = rememberSaveable { mutableStateOf(LetterDeckEditingMode.Search) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {

        val collapsibleContainerState = rememberCollapsibleContainerState()

        CollapsibleContainer(collapsibleContainerState) {

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {

                DeckEditingModeSelector(
                    selectedMode = deckEditingMode,
                    availableOptions = listOf(
                        LetterDeckEditingMode.Search,
                        LetterDeckEditingMode.Removal
                    )
                )

                AnimatedContent(
                    targetState = deckEditingMode.value,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (it) {
                        LetterDeckEditingMode.Search -> {
                            CharacterInputField(
                                isEnabled = !screenState.searching.value,
                                onInputSubmit = submitSearch
                            )
                        }

                        LetterDeckEditingMode.Removal -> Box(Modifier) // To avoid expand animation
                    }
                }

            }

        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(50.dp),
            modifier = Modifier.fillMaxWidth()
                .onGloballyPositioned { extraListSpacerState.updateList(it) }
                .nestedScroll(collapsibleContainerState.nestedScrollConnection)
        ) {

            items(screenState.listState.value) {
                ListItem(
                    item = it,
                    onClick = {
                        when (deckEditingMode.value) {
                            LetterDeckEditingMode.Search -> onItemClick(it)
                            LetterDeckEditingMode.Removal -> toggleRemoval(it)
                        }
                    }
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                extraListSpacerState.ExtraSpacer()
            }

        }

    }

}

private enum class LetterDeckEditingMode(
    override val icon: ImageVector,
    override val titleResolver: StringResolveScope<String>
) : DeckEditingMode {
    Search(
        icon = Icons.Default.Search,
        titleResolver = { deckEdit.editingModeSearchTitle }
    ),
    Removal(
        icon = Icons.Default.Close,
        titleResolver = { deckEdit.editingModeRemovalTitle }
    )
}

@Composable
private fun CharacterInputField(
    isEnabled: Boolean,
    onInputSubmit: (String) -> Unit
) {

    var enteredQuery by remember { mutableStateOf("") }

    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val handleSubmit: () -> Unit = {
        onInputSubmit(enteredQuery)
        enteredQuery = ""
        softwareKeyboardController?.hide()
    }

    AppSearchField(
        query = enteredQuery,
        onQueryChange = { enteredQuery = it },
        hint = resolveString { deckEdit.searchHint },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActionHandler { handleSubmit() },
        trailingContent = {
            IconButton(
                onClick = handleSubmit,
                enabled = isEnabled
            ) {
                Icon(Icons.Default.Search, null)
            }
        }
    )

}

@Composable
private fun LazyGridItemScope.ListItem(
    item: LetterDeckEditListItem,
    onClick: () -> Unit
) {

    Box(
        modifier = Modifier.animateItem()
            .clip(MaterialTheme.shapes.medium)
            .aspectRatio(1f)
            .clickable(onClick = onClick)
    ) {

        Text(
            text = item.character,
            modifier = Modifier.align(Alignment.Center),
            fontSize = 32.sp
        )

        DeckEditItemActionIndicator(
            action = item.action,
            modifier = Modifier.align(Alignment.BottomEnd)
        )

    }

}
