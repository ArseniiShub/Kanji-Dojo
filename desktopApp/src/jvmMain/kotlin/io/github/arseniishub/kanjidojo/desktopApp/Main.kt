package io.github.arseniishub.kanjidojo.desktopApp

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.compose.resources.painterResource
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.di.appModules
import io.github.arseniishub.kanjidojo.presentation.KanjiDojoApp
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.credits.GetCreditLibrariesUseCase

val desktopAppModule = module {
    factory<GetCreditLibrariesUseCase> { JvmGetCreditLibrariesUseCase }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
fun main(args: Array<String>) = application {

    val koinModuleList = appModules.plus(desktopAppModule)
    startKoin { loadKoinModules(koinModuleList) }

    // Fixed portrait window: keeps the Compact window-size class so the layout matches the phone app.
    val windowState = rememberWindowState(
        size = DpSize(360.dp, 760.dp)
    )

    Window(
        onCloseRequest = { exitApplication() },
        state = windowState,
        title = resolveString { appName },
        icon = painterResource(Res.drawable.windowIcon)
    ) {

        KanjiDojoApp(
            windowSizeClass = calculateWindowSizeClass()
        )

    }

}
