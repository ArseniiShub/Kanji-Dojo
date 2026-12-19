package io.github.arseniishub.kanjidojo.core

import androidx.appcompat.app.AppCompatDelegate
import io.github.arseniishub.kanjidojo.core.themeManager.ThemeManager
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract.AppPreferences
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesTheme
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

class AndroidThemeManager(appPreferences: AppPreferences, dispatcher: CoroutineDispatcher = Dispatchers.Main) :
    ThemeManager(appPreferences, dispatcher) {

    override fun platformInvalidate(theme: PreferencesTheme) {
        AppCompatDelegate.setDefaultNightMode(theme.toUIMode())
    }

    private fun PreferencesTheme.toUIMode(): Int = when (this) {
        PreferencesTheme.System -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        PreferencesTheme.Light -> AppCompatDelegate.MODE_NIGHT_NO
        PreferencesTheme.Dark, PreferencesTheme.Amoled -> AppCompatDelegate.MODE_NIGHT_YES
    }
}
