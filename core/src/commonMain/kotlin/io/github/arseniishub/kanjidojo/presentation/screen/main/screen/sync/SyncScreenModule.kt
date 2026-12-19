package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.sync

import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel

val syncScreenModule = module {

    multiplatformViewModel<SyncScreenContract.ViewModel> {
        SyncScreenViewModel(
            coroutineScope = it.component1(),
            syncManager = get(),
            appPreferences = get(),
            getLocalSyncDataInfoUseCase = get(),
            driveOAuthClient = get()
        )
    }

}