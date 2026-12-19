package io.github.arseniishub.kanjidojo.di

import io.github.arseniishub.kanjidojo.core.coreModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.mainScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.dailyLimit.dailyLimitScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.deckDetailsScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.deckEditScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.deckPickerScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.homeScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.commonDashboardComponentModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.generalDashboardScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.lettersDashboardScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.searchScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings.settingsScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.statsScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.vocabDashboardScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.infoScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.letterPracticeScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.vocabPracticeScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync.syncScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.vocabCardScreenModule
import org.koin.core.module.Module

private val screenModules = listOf(
    mainScreenModule,
    homeScreenModule,
    commonDashboardComponentModule,
    generalDashboardScreenModule,
    lettersDashboardScreenModule,
    vocabDashboardScreenModule,
    statsScreenModule,
    searchScreenModule,
    settingsScreenModule,
    deckPickerScreenModule,
    deckEditScreenModule,
    deckDetailsScreenModule,
    letterPracticeScreenModule,
    vocabPracticeScreenModule,
    infoScreenModule,
    syncScreenModule,
    dailyLimitScreenModule,

    vocabCardScreenModule,
)

val appModules: List<Module> = screenModules + listOf(
    coreModule,
    platformComponentsModule,
)
