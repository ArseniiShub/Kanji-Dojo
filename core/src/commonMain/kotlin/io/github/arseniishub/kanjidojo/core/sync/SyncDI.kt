package io.github.arseniishub.kanjidojo.core.sync

import org.koin.core.module.Module
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveOAuthClient
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveSyncApi
import io.github.arseniishub.kanjidojo.core.sync.use_case.ApplyRemoteSyncDataUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.CreateTrackingChangesSyncStateUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.DefaultApplyRemoteSyncDataUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.DefaultCreateTrackingChangesSyncStateUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.DefaultGetLocalSyncDataInfoUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.DefaultHandleSyncIntentUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.DefaultRefreshSyncStateUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.DefaultUploadSyncDataUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.GetLocalSyncDataInfoUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.HandleSyncIntentUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.RefreshSyncStateUseCase
import io.github.arseniishub.kanjidojo.core.sync.use_case.UploadSyncDataUseCase

fun Module.addSyncDefinitions() {

    single<SyncManager> {
        DefaultSyncManager(
            driveOAuthClient = get(),
            handleSyncIntentUseCase = get()
        )
    }

    single<DriveOAuthClient> {
        DriveOAuthClient(
            appPreferences = get(),
            networkClients = get(),
            externalUrlOpener = get()
        )
    }

    single<DriveSyncApi> {
        DriveSyncApi(
            appPreferences = get(),
            driveOAuthClient = get(),
            networkClients = get()
        )
    }

    factory<GetLocalSyncDataInfoUseCase> {
        DefaultGetLocalSyncDataInfoUseCase(
            appPreferences = get()
        )
    }

    factory<CreateTrackingChangesSyncStateUseCase> {
        DefaultCreateTrackingChangesSyncStateUseCase(
            appPreferences = get(),
            getLocalSyncDataInfoUseCase = get()
        )
    }

    factory<HandleSyncIntentUseCase> {
        DefaultHandleSyncIntentUseCase(
            refreshSyncStateUseCase = get(),
            uploadSyncDataUseCase = get(),
            applyRemoteSyncDataUseCase = get(),
            createTrackingChangesSyncStateUseCase = get()
        )
    }

    factory<RefreshSyncStateUseCase> {
        DefaultRefreshSyncStateUseCase(
            appPreferences = get(),
            getLocalSyncDataInfoUseCase = get(),
            driveSyncApi = get()
        )
    }

    factory<UploadSyncDataUseCase> {
        DefaultUploadSyncDataUseCase(
            appPreferences = get(),
            getLocalSyncDataInfoUseCase = get(),
            driveSyncApi = get(),
            syncBackupFileProvider = get(),
            platformFileHandler = get(),
            backupManager = get()
        )
    }

    factory<ApplyRemoteSyncDataUseCase> {
        DefaultApplyRemoteSyncDataUseCase(
            appPreferences = get(),
            driveSyncApi = get(),
            syncBackupFileProvider = get(),
            platformFileHandler = get(),
            backupManager = get()
        )
    }

}