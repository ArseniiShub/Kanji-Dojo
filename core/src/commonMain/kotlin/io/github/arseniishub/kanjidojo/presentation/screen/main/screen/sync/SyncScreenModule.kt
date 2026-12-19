package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import org.koin.dsl.module

val syncScreenModule = module {

    multiplatformViewModel<SyncScreenContract.ViewModel> {
        SyncScreenViewModel(
            coroutineScope = it.component1(),
            syncManager = get(),
            appPreferences = get(),
            getLocalSyncDataInfoUseCase = get(),
            driveOAuthClient = get(),
        )
    }
}
