package io.github.arseniishub.kanjidojo.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.koin.compose.koinInject
import io.github.arseniishub.kanjidojo.core.theme_manager.ThemeManager
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.common.ui.Orientation
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainScreen

@Composable
fun KanjiDojoApp(
    windowSizeClass: WindowSizeClass,
    themeManager: ThemeManager = koinInject()
) {

    val orientation = when (windowSizeClass.widthSizeClass) {
        WindowWidthSizeClass.Expanded -> Orientation.Landscape
        else -> Orientation.Portrait
    }

    AppTheme(
        useDarkTheme = themeManager.isDarkTheme,
        useAmoledTheme = themeManager.isAmoledTheme,
        orientation = orientation
    ) {
        Surface {
            Box(
                modifier = Modifier.safeDrawingPadding()
            ) {
                MainScreen()
            }
        }
    }

}