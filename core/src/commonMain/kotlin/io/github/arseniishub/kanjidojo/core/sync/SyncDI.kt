package io.github.arseniishub.kanjidojo.core.sync

import io.github.arseniishub.kanjidojo.core.sync.drive.DriveOAuthClient
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveSyncApi
import io.github.arseniishub.kanjidojo.core.sync.useCase.ApplyRemoteSyncDataUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.CreateTrackingChangesSyncStateUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.DefaultApplyRemoteSyncDataUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.DefaultCreateTrackingChangesSyncStateUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.DefaultGetLocalSyncDataInfoUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.DefaultHandleSyncIntentUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.DefaultRefreshSyncStateUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.DefaultUploadSyncDataUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.GetLocalSyncDataInfoUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.HandleSyncIntentUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.RefreshSyncStateUseCase
import io.github.arseniishub.kanjidojo.core.sync.useCase.UploadSyncDataUseCase
import org.koin.core.module.Module

fun Module.addSyncDefinitions() {
    single<SyncManager> {
        DefaultSyncManager(
            driveOAuthClient = get(),
            handleSyncIntentUseCase = get(),
        )
    }

    single<DriveOAuthClient> {
        DriveOAuthClient(
            appPreferences = get(),
            networkClients = get(),
            externalUrlOpener = get(),
        )
    }

    single<DriveSyncApi> {
        DriveSyncApi(
            appPreferences = get(),
            driveOAuthClient = get(),
            networkClients = get(),
        )
    }

    factory<GetLocalSyncDataInfoUseCase> {
        DefaultGetLocalSyncDataInfoUseCase(
            appPreferences = get(),
        )
    }

    factory<CreateTrackingChangesSyncStateUseCase> {
        DefaultCreateTrackingChangesSyncStateUseCase(
            appPreferences = get(),
            getLocalSyncDataInfoUseCase = get(),
        )
    }

    factory<HandleSyncIntentUseCase> {
        DefaultHandleSyncIntentUseCase(
            refreshSyncStateUseCase = get(),
            uploadSyncDataUseCase = get(),
            applyRemoteSyncDataUseCase = get(),
            createTrackingChangesSyncStateUseCase = get(),
        )
    }

    factory<RefreshSyncStateUseCase> {
        DefaultRefreshSyncStateUseCase(
            appPreferences = get(),
            getLocalSyncDataInfoUseCase = get(),
            driveSyncApi = get(),
        )
    }

    factory<UploadSyncDataUseCase> {
        DefaultUploadSyncDataUseCase(
            appPreferences = get(),
            getLocalSyncDataInfoUseCase = get(),
            driveSyncApi = get(),
            syncBackupFileProvider = get(),
            platformFileHandler = get(),
            backupManager = get(),
        )
    }

    factory<ApplyRemoteSyncDataUseCase> {
        DefaultApplyRemoteSyncDataUseCase(
            appPreferences = get(),
            driveSyncApi = get(),
            syncBackupFileProvider = get(),
            platformFileHandler = get(),
            backupManager = get(),
        )
    }
}
