package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.ExtraIcons
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.HomeOutline
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.StringResolveScope
import io.github.arseniishub.kanjidojo.presentation.common.textDp
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.GeneralDashboardScreen
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.LettersDashboardScreen
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreen
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings.SettingsScreen
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.StatsScreen
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.VocabDashboardScreen

enum class HomeScreenTab(
    val iconContent: @Composable () -> Unit,
    val titleResolver: StringResolveScope<String>,
    val content: @Composable (MainNavigationState) -> Unit,
) {

    GeneralDashboard(
        iconContent = { Icon(ExtraIcons.HomeOutline, null) },
        titleResolver = { home.generalDashboardTabLabel },
        content = { GeneralDashboardScreen(it) },
    ),
    LettersDashboard(
        iconContent = {
            Text(
                text = "字",
                fontSize = 18.textDp,
                fontWeight = FontWeight.Bold,
            )
        },
        titleResolver = { home.lettersDashboardTabLabel },
        content = { LettersDashboardScreen(mainNavigationState = it) },
    ),
    VocabDashboard(
        iconContent = {
            Text(
                text = "語",
                fontSize = 18.textDp,
                fontWeight = FontWeight.Bold,
            )
        },
        titleResolver = { home.vocabDashboardTabLabel },
        content = { VocabDashboardScreen(mainNavigationState = it) },
    ),
    Stats(
        iconContent = { Icon(Icons.Default.QueryStats, null) },
        titleResolver = { home.statsTabLabel },
        content = { StatsScreen() },
    ),
    Search(
        iconContent = { Icon(Icons.Default.Search, null) },
        titleResolver = { home.searchTabLabel },
        content = { SearchScreen(mainNavigationState = it) },
    ),
    Settings(
        iconContent = { Icon(Icons.Outlined.Settings, null) },
        titleResolver = { home.settingsTabLabel },
        content = { SettingsScreen(it) },
    ),
    ;

    val buttonTestTag = name

    companion object {
        val VisibleTabs: List<HomeScreenTab> = entries
    }
}

data class SyncIconState(val loading: Boolean = false, val indicator: SyncIconIndicator = SyncIconIndicator.Disabled)

enum class SyncIconIndicator {
    Disabled,
    PendingUpload,
    UpToDate,
    Canceled,
    Error,
    Conflict,
}
