package io.github.arseniishub.kanjidojo.di

import org.koin.core.module.Module
import io.github.arseniishub.kanjidojo.core.coreModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.mainScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.daily_limit.dailyLimitScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.deckDetailsScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_edit.deckEditScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_picker.deckPickerScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.homeScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.commonDashboardComponentModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.general_dashboard.generalDashboardScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard.lettersDashboardScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.searchScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings.settingsScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.stats.statsScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.vocabDashboardScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.infoScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_letter.letterPracticeScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.vocabPracticeScreenModule
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync.syncScreenModule

import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocab_card.vocabCardScreenModule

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

    vocabCardScreenModule
)

val appModules: List<Module> = screenModules + listOf(
    coreModule,
    platformComponentsModule
)