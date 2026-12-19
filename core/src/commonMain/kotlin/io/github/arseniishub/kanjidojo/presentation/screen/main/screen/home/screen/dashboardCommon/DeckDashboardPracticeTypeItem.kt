package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.presentation.common.AppDropdownMenu
import io.github.arseniishub.kanjidojo.presentation.common.ScreenLetterPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.ScreenPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import kotlin.math.max

data class DeckDashboardPracticeTypeItem<T : ScreenPracticeType>(val practiceType: T, val hasPendingReviews: Boolean)

typealias LetterDeckDashboardPracticeTypeItem = DeckDashboardPracticeTypeItem<ScreenLetterPracticeType>
typealias VocabDeckDashboardPracticeTypeItem = DeckDashboardPracticeTypeItem<ScreenVocabPracticeType>

@Composable
fun <T : ScreenPracticeType> AnimatedContentScope.DeckDashboardBottomBar(
    items: List<DeckDashboardPracticeTypeItem<T>>,
    selectedItem: MutableState<DeckDashboardPracticeTypeItem<T>>,
    onFabClick: () -> Unit,
) {
    DeckDashboardBottomBarLayout(
        modifier = Modifier.fillMaxWidth(),
        centralContent = {
            var dropdownExpanded by remember { mutableStateOf(false) }
            val item = selectedItem.value
            Box {
                Row(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = { dropdownExpanded = true })
                        .padding(ButtonDefaults.TextButtonContentPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val practiceTypeLabel = resolveString(item.practiceType.titleResolver)
                    Text(
                        text = resolveString {
                            commonDashboard.selectedPracticeTypeTemplate(practiceTypeLabel)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Light,
                    )
                    Icon(Icons.Default.ArrowDropDown, null)
                }

                AppDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                ) {
                    items.forEach { dropDownItem ->
                        PracticeTypeDropdownItem(
                            practiceType = dropDownItem.practiceType,
                            showIndicator = dropDownItem.hasPendingReviews,
                            onClick = {
                                selectedItem.value = dropDownItem
                                dropdownExpanded = false
                            },
                        )
                    }
                }
            }
        },
        fabContent = {
            FloatingActionButton(
                onClick = onFabClick,
                modifier = Modifier.animateEnterExit(
                    enter = scaleIn(),
                    exit = scaleOut(),
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                )
            }
        },
    )
}

private val ExtraBackgroundVerticalPadding = 4.dp

@Composable
private fun DeckDashboardBottomBarLayout(
    centralContent: @Composable () -> Unit,
    fabContent: @Composable () -> Unit,
    modifier: Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier.padding(vertical = ExtraBackgroundVerticalPadding),
            ) {
                centralContent()
            }

            fabContent()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(false) { }, // Prevents clicks from passing through
            ) {
                HorizontalDivider(Modifier.width(380.dp).align(Alignment.TopCenter))
            }
        },
    ) { measurables, constraints ->

        val fabPadding = 20.dp.roundToPx()

        val indicatorPlaceable = measurables[0].measure(constraints.copy(minWidth = 0))
        val fabPlaceable = measurables[1].measure(constraints.copy(minWidth = 0))
        val backgroundPlaceable = measurables[2].measure(
            constraints.copy(maxHeight = indicatorPlaceable.height),
        )

        val availableWidth = constraints.maxWidth
        val minWidthIfSingleLine = availableWidth / 2 + indicatorPlaceable.width / 2 +
            fabPlaceable.width + fabPadding * 2

        val fitsSingleLine = availableWidth > minWidthIfSingleLine

        val height: Int = when {
            fitsSingleLine -> max(indicatorPlaceable.height, fabPlaceable.height + fabPadding)
            else -> indicatorPlaceable.height + fabPadding + fabPlaceable.height
        }

        val indicatorY = height - indicatorPlaceable.height

        layout(
            width = availableWidth,
            height = height,
        ) {
            backgroundPlaceable.place(
                x = 0,
                y = indicatorY,
            )

            fabPlaceable.place(
                x = constraints.maxWidth - fabPlaceable.width - fabPadding,
                y = 0,
            )

            indicatorPlaceable.place(
                x = availableWidth / 2 - indicatorPlaceable.width / 2,
                y = indicatorY,
            )
        }
    }
}

/**
 * Bottom bar shown in [DeckDashboardListMode.SortMode] instead of the practice type
 * selector: cancel/apply buttons for the pending deck order.
 *
 * Rendered through the same [DeckDashboardBottomBarLayout] as the practice type bar,
 * so both modes take up exactly the same space and nothing jumps when switching.
 */
@Composable
fun DeckDashboardSortBottomBar(onCancel: () -> Unit, onApply: () -> Unit, modifier: Modifier = Modifier) {
    val strings = resolveString { commonDashboard }

    DeckDashboardBottomBarLayout(
        modifier = modifier.fillMaxWidth(),
        centralContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SortModeButton(
                    title = strings.sortCancelButton,
                    icon = Icons.Default.Clear,
                    onClick = onCancel,
                    roundedStart = true,
                    modifier = Modifier.weight(1f),
                )
                SortModeButton(
                    title = strings.sortAcceptButton,
                    icon = Icons.Default.Check,
                    onClick = onApply,
                    roundedStart = false,
                    modifier = Modifier.weight(1f),
                )
            }
        },
        fabContent = {
            // invisible placeholder: keeps the bar geometry identical to the
            // practice type bottom bar, which has a floating action button here
            Box(Modifier.size(56.dp))
        },
    )
}

/**
 * Bottom bar shown in [DeckDashboardListMode.MergeMode] instead of the practice type
 * selector: a cancel button and a merge button that stays disabled until at least two
 * decks are selected and a title is entered.
 *
 * Rendered through the same [DeckDashboardBottomBarLayout] as the practice type bar,
 * so both modes take up exactly the same space and nothing jumps when switching.
 */
@Composable
fun DeckDashboardMergeBottomBar(
    onCancel: () -> Unit,
    onApply: () -> Unit,
    applyEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = resolveString { commonDashboard }

    DeckDashboardBottomBarLayout(
        modifier = modifier.fillMaxWidth(),
        centralContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SortModeButton(
                    title = strings.mergeCancelButton,
                    icon = Icons.Default.Clear,
                    onClick = onCancel,
                    roundedStart = true,
                    modifier = Modifier.weight(1f),
                )
                SortModeButton(
                    title = strings.mergeAcceptButton,
                    icon = Icons.Default.Check,
                    onClick = onApply,
                    enabled = applyEnabled,
                    roundedStart = false,
                    modifier = Modifier.weight(1f),
                )
            }
        },
        fabContent = {
            // invisible placeholder: keeps the bar geometry identical to the
            // practice type bottom bar, which has a floating action button here
            Box(Modifier.size(56.dp))
        },
    )
}

private val sortModeButtonCornerRadius = 12.dp

@Composable
private fun RowScope.SortModeButton(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    roundedStart: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val buttonShape = if (roundedStart) {
        RoundedCornerShape(
            topStart = sortModeButtonCornerRadius,
            bottomStart = sortModeButtonCornerRadius,
        )
    } else {
        RoundedCornerShape(
            topEnd = sortModeButtonCornerRadius,
            bottomEnd = sortModeButtonCornerRadius,
        )
    }
    // disabled buttons keep the chip geometry but fade their content
    // (0.38f is the Material disabled content alpha)
    val contentColor = if (enabled) {
        LocalContentColor.current
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    // same structure as the practice type selector chip, so the buttons have
    // exactly the same size as the element they replace
    Row(
        modifier = modifier
            .clip(buttonShape)
            .background(MaterialTheme.colorScheme.surfaceVariant, buttonShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(ButtonDefaults.TextButtonContentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.padding(end = 8.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Light,
            color = contentColor,
        )
    }
}
