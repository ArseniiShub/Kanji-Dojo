package io.github.arseniishub.kanjidojo.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.arseniishub.kanjidojo.JvmMainBuildConfig
import io.github.arseniishub.kanjidojo.core.appData.AppDataDatabaseProvider
import io.github.arseniishub.kanjidojo.core.appData.JvmAppDataDatabaseProvider
import io.github.arseniishub.kanjidojo.core.backup.BackupArchiveHandler
import io.github.arseniishub.kanjidojo.core.backup.JvmBackupArchiveHandler
import io.github.arseniishub.kanjidojo.core.file.JvmPlatformFileHandler
import io.github.arseniishub.kanjidojo.core.file.PlatformFileHandler
import io.github.arseniishub.kanjidojo.core.getUserPreferencesFile
import io.github.arseniishub.kanjidojo.core.logger.LoggerConfiguration
import io.github.arseniishub.kanjidojo.core.sync.JvmSyncBackupFileProvider
import io.github.arseniishub.kanjidojo.core.sync.SyncBackupFileProvider
import io.github.arseniishub.kanjidojo.core.tts.JavaKanaTtsManager
import io.github.arseniishub.kanjidojo.core.tts.KanaTtsManager
import io.github.arseniishub.kanjidojo.core.tts.Neural2BKanaVoiceData
import io.github.arseniishub.kanjidojo.core.userData.JvmUserDataDatabasePlatformHandler
import io.github.arseniishub.kanjidojo.core.userData.database.UserDataDatabaseContract
import io.github.arseniishub.kanjidojo.core.userData.preferences.DefaultUserPreferencesMigrationManager
import io.github.arseniishub.kanjidojo.presentation.backupScreenComponents
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformComponentsModule: Module = module {

    factory { LoggerConfiguration(true) }

    factory<KanaTtsManager> {
        JavaKanaTtsManager(
            voiceData = Neural2BKanaVoiceData(
                assetPath = "files/${JvmMainBuildConfig.kanaVoiceAssetName}",
            ),
        )
    }

    single<AppDataDatabaseProvider> {
        JvmAppDataDatabaseProvider()
    }

    single<SyncBackupFileProvider> {
        JvmSyncBackupFileProvider()
    }

    single<io.github.arseniishub.kanjidojo.core.sync.drive.ExternalUrlOpener> {
        io.github.arseniishub.kanjidojo.core.sync.drive.JvmExternalUrlOpener()
    }

    single<DataStore<*>> {
        PreferenceDataStoreFactory.create(
            migrations = DefaultUserPreferencesMigrationManager.DefaultMigrations,
            produceFile = { getUserPreferencesFile() },
        )
    }

    single<UserDataDatabaseContract.PlatformHandler> {
        JvmUserDataDatabasePlatformHandler(
            migrationProvider = get(),
        )
    }

    factory<PlatformFileHandler> {
        JvmPlatformFileHandler()
    }

    factory<BackupArchiveHandler> { JvmBackupArchiveHandler() }

    backupScreenComponents()
}
