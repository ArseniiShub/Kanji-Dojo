package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings.items.DailyResetTimeSettingItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings.items.DefaultHomeTabSettingItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings.items.ThemeSettingItem
import org.koin.core.qualifier.qualifier
import org.koin.dsl.module

val defaultSettingItemsQualifier = qualifier("default_setting_items")
val settingItemsQualifier = qualifier("setting_items")

val settingsScreenModule = module {

    multiplatformViewModel<SettingsScreenContract.ViewModel> {
        SettingsScreenViewModel(
            coroutineScope = it.component1(),
            defaultSettingItems = get(defaultSettingItemsQualifier),
            customSettingItems = get(settingItemsQualifier),
        )
    }

    factory(defaultSettingItemsQualifier) {
        listOf(
            ThemeSettingItem(themeManager = get()),
            DefaultHomeTabSettingItem(appPreferences = get()),
            DailyResetTimeSettingItem(appPreferences = get()),
        )
    }

    factory(settingItemsQualifier) { listOf<SettingsScreenContract.ListItem>() }
}
