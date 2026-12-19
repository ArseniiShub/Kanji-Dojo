package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard

import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.LetterDeckDashboardItem


data class LettersDashboardScreenData(
    val items: List<LetterDeckDashboardItem>,
    val dailyLimitEnabled: Boolean
)
