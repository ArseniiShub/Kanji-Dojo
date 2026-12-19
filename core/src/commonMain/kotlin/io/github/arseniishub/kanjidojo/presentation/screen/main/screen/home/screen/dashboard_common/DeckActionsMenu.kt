package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.arseniishub.kanjidojo.presentation.common.AppDropdownMenu
import io.github.arseniishub.kanjidojo.presentation.common.AppDropdownMenuItem
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.CallMerge
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.ExtraIcons
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString

/**
 * Menu opened by long-pressing a deck row in browsing mode: the entry point for
 * [DeckDashboardListMode.SortMode] and [DeckDashboardListMode.MergeMode]
 * (both require more than one deck).
 */
@Composable
fun DeckActionsMenu(
    onDismiss: () -> Unit,
    onSortClick: () -> Unit,
    onMergeClick: () -> Unit,
) {

    val strings = resolveString { commonDashboard }

    AppDropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss
    ) {

        AppDropdownMenuItem(
            onClick = onSortClick,
            content = {
                Icon(Icons.Outlined.DragIndicator, null)
                Text(strings.sortButton)
            }
        )

        AppDropdownMenuItem(
            onClick = onMergeClick,
            content = {
                Icon(ExtraIcons.CallMerge, null)
                Text(strings.mergeButton)
            }
        )

    }

}