package io.github.arseniishub.kanjidojo.di

import android.app.ActivityManager
import android.content.pm.ApplicationInfo
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.WorkManager
import io.github.arseniishub.kanjidojo.AndroidMainBuildConfig
import io.github.arseniishub.kanjidojo.core.AndroidThemeManager
import io.github.arseniishub.kanjidojo.core.appData.AndroidAppDataDatabaseProvider
import io.github.arseniishub.kanjidojo.core.appData.AppDataDatabaseProvider
import io.github.arseniishub.kanjidojo.core.backup.AndroidBackupArchiveHandler
import io.github.arseniishub.kanjidojo.core.backup.BackupArchiveHandler
import io.github.arseniishub.kanjidojo.core.file.AndroidPlatformFileHandler
import io.github.arseniishub.kanjidojo.core.file.PlatformFileHandler
import io.github.arseniishub.kanjidojo.core.logger.LoggerConfiguration
import io.github.arseniishub.kanjidojo.core.notification.ReminderNotificationContract
import io.github.arseniishub.kanjidojo.core.notification.ReminderNotificationHandleScheduledActionUseCase
import io.github.arseniishub.kanjidojo.core.notification.ReminderNotificationManager
import io.github.arseniishub.kanjidojo.core.notification.ReminderNotificationScheduler
import io.github.arseniishub.kanjidojo.core.sync.AndroidSyncBackupFileProvider
import io.github.arseniishub.kanjidojo.core.sync.SyncBackupFileProvider
import io.github.arseniishub.kanjidojo.core.themeManager.ThemeManager
import io.github.arseniishub.kanjidojo.core.tts.AndroidKanaTtsManager
import io.github.arseniishub.kanjidojo.core.tts.KanaTtsManager
import io.github.arseniishub.kanjidojo.core.tts.Neural2BKanaVoiceData
import io.github.arseniishub.kanjidojo.core.userData.AndroidUserDataDatabasePlatformHandler
import io.github.arseniishub.kanjidojo.core.userData.database.UserDataDatabaseContract
import io.github.arseniishub.kanjidojo.core.userData.preferences.DefaultUserPreferencesMigrationManager
import io.github.arseniishub.kanjidojo.presentation.backupScreenComponents
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings.AndroidReminderSettingListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.settings.settingItemsQualifier
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformComponentsModule: Module = module {

    factory {
        // AGP 9 Android-KMP plugin has no generated BuildConfig; FLAG_DEBUGGABLE mirrors BuildConfig.DEBUG.
        LoggerConfiguration(
            isEnabled = (androidContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
        )
    }

    factory { ExoPlayer.Builder(androidContext()).build() }

    factory<SyncBackupFileProvider> {
        AndroidSyncBackupFileProvider(
            context = androidContext(),
        )
    }

    factory<io.github.arseniishub.kanjidojo.core.sync.drive.ExternalUrlOpener> {
        io.github.arseniishub.kanjidojo.core.sync.drive.AndroidExternalUrlOpener(
            context = androidContext(),
        )
    }

    factory<KanaTtsManager> {
        AndroidKanaTtsManager(
            player = get(),
            voiceData = Neural2BKanaVoiceData(
                assetPath = "files/${AndroidMainBuildConfig.kanaVoiceAssetName}",
            ),
        )
    }

    single<AppDataDatabaseProvider> {
        AndroidAppDataDatabaseProvider(
            context = androidContext(),
        )
    }

    single<UserDataDatabaseContract.PlatformHandler> {
        AndroidUserDataDatabasePlatformHandler(
            context = androidContext(),
            migrationProvider = get(),
        )
    }

    factory<PlatformFileHandler> {
        AndroidPlatformFileHandler(
            contentResolver = androidContext().contentResolver,
        )
    }

    factory<BackupArchiveHandler> {
        AndroidBackupArchiveHandler(
            contentResolver = androidContext().contentResolver,
        )
    }

    single<DataStore<*>> {
        PreferenceDataStoreFactory.create(
            migrations = DefaultUserPreferencesMigrationManager.DefaultMigrations,
            produceFile = { androidContext().preferencesDataStoreFile("preferences") },
        )
    }

    single<ThemeManager> {
        AndroidThemeManager(appPreferences = get())
    }

    factory<WorkManager> { WorkManager.getInstance(androidContext()) }
    factory<NotificationManagerCompat> { NotificationManagerCompat.from(androidContext()) }
    factory<ActivityManager> { androidContext().getSystemService<ActivityManager>()!! }

    factory<ReminderNotificationContract.Scheduler> {
        ReminderNotificationScheduler(
            workManger = get(),
            timeUtils = get(),
        )
    }

    factory<ReminderNotificationContract.Manager> {
        ReminderNotificationManager(
            context = androidContext(),
            notificationManager = get(),
        )
    }

    factory<ReminderNotificationContract.HandleScheduledActionUseCase> {
        ReminderNotificationHandleScheduledActionUseCase(
            activityManager = get(),
            letterSrsManager = get(),
            vocabSrsManager = get(),
            notificationManager = get(),
            appPreferences = get(),
            scheduler = get(),
        )
    }

    factory {
        AndroidReminderSettingListItem(
            appPreferences = get(),
            reminderScheduler = get(),
        )
    }

    factory(settingItemsQualifier) {
        listOf(
            get<AndroidReminderSettingListItem>(),
        )
    }

    backupScreenComponents()
}
