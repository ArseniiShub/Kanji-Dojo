package io.github.arseniishub.kanjidojo.core.theme_manager

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesTheme


open class ThemeManager(
    private val appPreferences: PreferencesContract.AppPreferences,
    dispatcher: CoroutineDispatcher = Dispatchers.Unconfined
) {

    protected val coroutineScope = CoroutineScope(dispatcher)

    // Load the persisted theme asynchronously; the constructor must not block on DataStore I/O.
    private val _currentTheme = mutableStateOf(value = PreferencesTheme.System)
    val currentTheme: State<PreferencesTheme> = _currentTheme

    init {
        coroutineScope.launch {
            _currentTheme.value = appPreferences.theme.get()
        }
        appPreferences.theme
            .onModified
            .onEach { invalidate() }
            .launchIn(coroutineScope)
    }

    fun changeTheme(theme: PreferencesTheme) {
        coroutineScope.launch { appPreferences.theme.set(theme) }
    }

    fun invalidate() {
        Logger.logMethod()
        coroutineScope.launch {
            val currentTheme = appPreferences.theme.get()
            _currentTheme.value = currentTheme
            platformInvalidate(currentTheme)
        }
    }

    open fun platformInvalidate(theme: PreferencesTheme) {}

    val isDarkTheme: Boolean
        @Composable
        get() = when (currentTheme.value) {
            PreferencesTheme.System -> isSystemInDarkTheme()
            PreferencesTheme.Light -> false
            PreferencesTheme.Dark, PreferencesTheme.Amoled -> true
        }

    val isAmoledTheme: Boolean
        get() = currentTheme.value == PreferencesTheme.Amoled

}

val LocalThemeManager = compositionLocalOf<ThemeManager> {
    throw IllegalStateException("ThemeManager is not initialized")
}