package io.github.arseniishub.kanjidojo.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import org.koin.core.module.Module
import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.JvmMainBuildConfig
import io.github.arseniishub.kanjidojo.core.app_data.AppDataDatabaseProvider
import io.github.arseniishub.kanjidojo.core.app_data.JvmAppDataDatabaseProvider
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
import io.github.arseniishub.kanjidojo.core.user_data.JvmUserDataDatabasePlatformHandler
import io.github.arseniishub.kanjidojo.core.user_data.database.UserDataDatabaseContract
import io.github.arseniishub.kanjidojo.core.user_data.preferences.DefaultUserPreferencesMigrationManager
import io.github.arseniishub.kanjidojo.presentation.backupScreenComponents


actual val platformComponentsModule: Module = module {

    factory { LoggerConfiguration(true) }

    factory<KanaTtsManager> {
        JavaKanaTtsManager(
            voiceData = Neural2BKanaVoiceData(
                assetPath = "files/${JvmMainBuildConfig.kanaVoiceAssetName}"
            )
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
            produceFile = { getUserPreferencesFile() }
        )
    }

    single<UserDataDatabaseContract.PlatformHandler> {
        JvmUserDataDatabasePlatformHandler(
            migrationProvider = get()
        )
    }

    factory<PlatformFileHandler> {
        JvmPlatformFileHandler()
    }

    factory<BackupArchiveHandler> { JvmBackupArchiveHandler() }

    backupScreenComponents()

}