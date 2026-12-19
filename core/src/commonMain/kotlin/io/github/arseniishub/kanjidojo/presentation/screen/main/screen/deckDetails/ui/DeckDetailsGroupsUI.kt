package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.presentation.common.CollapsibleContainer
import io.github.arseniishub.kanjidojo.presentation.common.ExtraListSpacerState
import io.github.arseniishub.kanjidojo.presentation.common.copyCentered
import io.github.arseniishub.kanjidojo.presentation.common.extraSpacer
import io.github.arseniishub.kanjidojo.presentation.common.rememberCollapsibleContainerState
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.ExtraIcons
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.RadioButtonChecked
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.RadioButtonUnchecked
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.DeckDetailsConfigurationRow
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsVisibleData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.toColor

private enum class GroupItemState { Default, Selected, Unselected }

@Composable
fun DeckDetailsGroupsUI(
    configuration: DeckDetailsConfiguration.LetterDeckConfiguration,
    visibleData: DeckDetailsVisibleData.Groups,
    selectionModeEnabled: MutableState<Boolean>,
    extraListSpacerState: ExtraListSpacerState,
    onConfigurationUpdate: (DeckDetailsConfiguration.LetterDeckConfiguration) -> Unit,
    selectGroup: (DeckDetailsListItem.Group) -> Unit,
    toggleGroupSelection: (DeckDetailsListItem.Group) -> Unit,
) {
    if (visibleData.items.isEmpty()) {
        Column {
            DeckDetailsConfigurationRow(
                configuration = configuration,
                kanaGroupsMode = visibleData.kanaGroupsMode,
                onConfigurationUpdate = onConfigurationUpdate,
            )

            Text(
                text = resolveString { deckDetails.emptyListMessage },
                modifier = Modifier.padding(horizontal = 20.dp)
                    .weight(1f)
                    .fillMaxWidth()
                    .wrapContentSize(),
            )
        }
        return
    }

    Column {
        val collapsibleConfigurationContainerState = rememberCollapsibleContainerState()

        CollapsibleContainer(
            state = collapsibleConfigurationContainerState,
            modifier = Modifier.fillMaxWidth(),
        ) {
            DeckDetailsConfigurationRow(
                configuration = configuration,
                kanaGroupsMode = visibleData.kanaGroupsMode,
                onConfigurationUpdate = onConfigurationUpdate,
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .wrapContentSize(Alignment.TopCenter)
                .nestedScroll(collapsibleConfigurationContainerState.nestedScrollConnection),
        ) {
            items(
                items = visibleData.items,
                key = { it.key.value },
            ) { group ->

                WordItem(
                    group = group,
                    state = when {
                        !selectionModeEnabled.value -> GroupItemState.Default
                        group.selected.value -> GroupItemState.Selected
                        else -> GroupItemState.Unselected
                    },
                    onClick = {
                        if (selectionModeEnabled.value) {
                            toggleGroupSelection(group)
                        } else {
                            selectGroup(group)
                        }
                    },
                    modifier = Modifier,
                )
            }

            extraListSpacerState.extraSpacer(this)
        }
    }
}

@Composable
private fun WordItem(
    group: DeckDetailsListItem.Group,
    state: GroupItemState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .background(group.reviewState.toColor(), CircleShape)
                .size(8.dp),
        )

        Text(
            text = resolveString {
                deckDetails.listGroupTitle(
                    group.index,
                    group.items.joinToString("") { it.character },
                )
            },
            style = MaterialTheme.typography.bodyLarge.copyCentered(),
            maxLines = 1,
            modifier = Modifier.weight(1f),
            overflow = TextOverflow.Ellipsis,
        )

        if (state != GroupItemState.Default) {
            Icon(
                imageVector = if (state == GroupItemState.Selected) {
                    ExtraIcons.RadioButtonChecked
                } else {
                    ExtraIcons.RadioButtonUnchecked
                },
                contentDescription = null,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}
