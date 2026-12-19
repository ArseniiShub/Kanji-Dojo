package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.presentation.common.AppDropdownMenuItem
import io.github.arseniishub.kanjidojo.presentation.common.ExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.ScreenPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.textDp
import io.github.arseniishub.kanjidojo.presentation.common.ui.FilledTextField
import io.github.arseniishub.kanjidojo.presentation.common.ui.LocalOrientation
import io.github.arseniishub.kanjidojo.presentation.common.ui.Orientation
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun DeckDashboardLoadedStateContainer(
    extraListSpacerState: ExtraListSpacerState,
    lazyListState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val orientation = LocalOrientation.current

    LazyColumn(
        state = lazyListState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxSize()
            .wrapContentWidth()
            .widthIn(max = 400.dp)
            .onGloballyPositioned { extraListSpacerState.updateList(it) },
    ) {
        if (orientation == Orientation.Landscape) {
            item { Spacer(Modifier.height(20.dp)) }
        }

        content()

        item { extraListSpacerState.ExtraSpacer() }
    }
}

/**
 * Drag-and-drop reordering state for the deck list in [DeckDashboardListMode.SortMode].
 *
 * Deck rows are keyed as `modeName to deckId` (see [addSortItems]), so the deck ids
 * are extracted from the lazy item keys when the order changes.
 */
@Composable
fun rememberDeckSortReorderableState(
    lazyListState: LazyListState,
    listState: DeckDashboardListState,
): ReorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
    val sortMode = listState.mode.value as? DeckDashboardListMode.SortMode
        ?: return@rememberReorderableLazyListState
    val fromDeckId = from.key.deckIdFromSortItemKey()
    val toDeckId = to.key.deckIdFromSortItemKey()
    if (fromDeckId == null || toDeckId == null) return@rememberReorderableLazyListState
    val currentList = sortMode.reorderedList.value
    val fromIndex = currentList.indexOfFirst { it.deckId == fromDeckId }
    val toIndex = currentList.indexOfFirst { it.deckId == toDeckId }
    if (fromIndex < 0 || toIndex < 0) return@rememberReorderableLazyListState
    sortMode.reorderedList.value = currentList.toMutableList().apply {
        add(toIndex, removeAt(fromIndex))
    }
}

private fun Any.deckIdFromSortItemKey(): Long? = (this as? Pair<*, *>)?.second as? Long

fun DeckDashboardListState.addMergeItems(scope: LazyListScope, listMode: DeckDashboardListMode.MergeMode) =
    scope.apply {
        var title by listMode.title
        var selected by listMode.selected

        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val strings = resolveString { commonDashboard }
                Text(
                    text = strings.mergeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                FilledTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    hintContent = {
                        Text(
                            text = strings.mergeTitleHint,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.mergeSelectedCount(selected.size),
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { selected = emptySet() },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Text(strings.mergeClearSelectionButton)
                        Icon(Icons.Default.Clear, null)
                    }
                }
            }
        }

        val listModeKey = DeckDashboardListMode.MergeMode::class.simpleName

        items(
            items = items,
            key = { listModeKey to it.deckId },
        ) {
            val isSelected = selected.contains(it.deckId)
            val onClick = {
                selected = selected.run { if (isSelected) minus(it.deckId) else plus(it.deckId) }
            }
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClick = onClick)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = it.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                RadioButton(
                    selected = isSelected,
                    onClick = onClick,
                )
            }
        }
    }

fun DeckDashboardListState.addSortItems(
    scope: LazyListScope,
    listMode: DeckDashboardListMode.SortMode,
    reorderableState: ReorderableLazyListState,
    showNewIndicator: Boolean,
    studyProgressOf: (DeckDashboardItem) -> DeckStudyProgress<*>,
    showSortTitle: Boolean,
) = scope.apply {
    var reorderedList by listMode.reorderedList

    if (showSortTitle) {
        // same height as the search field item in browsing mode
        // (48dp field + 2x16dp vertical margins), so the decks don't jump
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = resolveString { commonDashboard.sortTitle },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    val listModeKey = DeckDashboardListMode.SortMode::class.simpleName

    itemsIndexed(
        items = reorderedList,
        key = { _, item -> listModeKey to item.deckId },
    ) { _, item ->
        ReorderableItem(
            state = reorderableState,
            key = listModeKey to item.deckId,
        ) { isDragging ->
            DeckDashboardSortListItem(
                title = item.title,
                elapsedSinceLastReview = item.elapsedSinceLastReview,
                showNewIndicator = showNewIndicator,
                studyProgress = studyProgressOf(item),
                isDragging = isDragging,
                modifier = Modifier.draggableHandle(),
            )
        }
    }
}

private const val INLINE_ICON_ID = "icon"

@Composable
fun DeckDashboardEmptyState() {
    Text(
        text = resolveString { commonDashboard.emptyScreenMessage(INLINE_ICON_ID) },
        inlineContent = mapOf(
            INLINE_ICON_ID to InlineTextContent(
                placeholder = Placeholder(
                    width = 24.textDp,
                    height = 24.textDp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                ),
                children = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.fillMaxSize()
                            .background(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.shapes.small,
                            )
                            .padding(4.dp),
                    )
                },
            ),
        ),
        modifier = Modifier
            .fillMaxSize()
            .wrapContentSize()
            .widthIn(max = 400.dp)
            .padding(horizontal = 20.dp),
        textAlign = TextAlign.Center,
    )
}

@Composable
fun PracticeTypeDropdownItem(practiceType: ScreenPracticeType, showIndicator: Boolean, onClick: () -> Unit) {
    AppDropdownMenuItem(
        content = {
            Text(
                text = resolveString(practiceType.titleResolver),
                modifier = Modifier.weight(1f),
            )
            IndicatorCircle(
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.alpha(if (showIndicator) 1f else 0f),
            )
        },
        onClick = onClick,
    )
}

private val SrsIndicatorCircleMinSize = 8.dp

@Composable
fun IndicatorCircle(
    color: Color = MaterialTheme.colorScheme.primary,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.sizeIn(SrsIndicatorCircleMinSize, SrsIndicatorCircleMinSize)
            .background(color, shape),
    )
}
