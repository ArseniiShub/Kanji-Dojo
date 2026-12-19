package io.github.arseniishub.kanjidojo.core

import kotlinx.serialization.json.Json
import org.koin.dsl.binds
import org.koin.dsl.module
import io.github.arseniishub.kanjidojo.core.app_data.AppDataDatabaseProvider
import io.github.arseniishub.kanjidojo.core.app_data.AppDataRepository
import io.github.arseniishub.kanjidojo.core.app_data.SqlDelightAppDataRepository
import io.github.arseniishub.kanjidojo.core.backup.BackupManager
import io.github.arseniishub.kanjidojo.core.backup.BackupRestoreCompletionNotifier
import io.github.arseniishub.kanjidojo.core.backup.BackupRestoreEventsProvider
import io.github.arseniishub.kanjidojo.core.backup.BackupRestoreObservable
import io.github.arseniishub.kanjidojo.core.backup.DefaultBackupManager
import io.github.arseniishub.kanjidojo.core.japanese.CharacterClassifier
import io.github.arseniishub.kanjidojo.core.japanese.DefaultCharacterClassifier
import io.github.arseniishub.kanjidojo.core.srs.applySrsDefinitions
import io.github.arseniishub.kanjidojo.core.sync.addSyncDefinitions
import io.github.arseniishub.kanjidojo.core.theme_manager.ThemeManager
import io.github.arseniishub.kanjidojo.core.time.DefaultTimeUtils
import io.github.arseniishub.kanjidojo.core.time.TimeUtils
import io.github.arseniishub.kanjidojo.core.user_data.database.addUserDataDatabaseDefinitions
import io.github.arseniishub.kanjidojo.core.user_data.preferences.BackupPropertiesHolder
import io.github.arseniishub.kanjidojo.core.user_data.preferences.DataStorePreferencesManager
import io.github.arseniishub.kanjidojo.core.user_data.preferences.DefaultPreferencesBackupManager
import io.github.arseniishub.kanjidojo.core.user_data.preferences.DefaultUserPreferencesMigrationManager
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesBackupManager
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesManager
import io.github.arseniishub.kanjidojo.core.user_data.preferences.UserPreferencesMigrationManager

val coreModule = module {

    applySrsDefinitions()
    addNetworkClientsDefinitions()
    addSyncDefinitions()
    addUserDataDatabaseDefinitions()

    single<AppDataRepository> {
        val deferredDatabase = get<AppDataDatabaseProvider>().provideAsync()
        SqlDelightAppDataRepository(deferredDatabase)
    }

    factory<PreferencesBackupManager> {
        DefaultPreferencesBackupManager(
            preferencesManager = get(),
            backupPropertiesHolder = get(),
            timeUtils = get()
        )
    }

    single<UserPreferencesMigrationManager> {
        DefaultUserPreferencesMigrationManager(
            dataStore = get()
        )
    }

    single {
        DataStorePreferencesManager(
            dataStore = get(),
            migrationManager = get(),
            timeUtils = get()
        )
    } binds arrayOf(
        PreferencesManager::class,
        BackupPropertiesHolder::class
    )

    single<PreferencesContract.AppPreferences> { get<PreferencesManager>().appPreferences }

    single<PreferencesContract.PracticePreferences> { get<PreferencesManager>().practicePreferences }

    single { BackupRestoreObservable() } binds arrayOf(
        BackupRestoreCompletionNotifier::class,
        BackupRestoreEventsProvider::class
    )

    factory<BackupManager> {
        DefaultBackupManager(
            userDataDatabaseManager = get(),
            preferencesBackupManager = get(),
            archiveHandler = get(),
            restoreCompletionNotifier = get()
        )
    }

    factory<TimeUtils> { DefaultTimeUtils }

    single<ThemeManager> {
        ThemeManager(appPreferences = get())
    }

    single<CharacterClassifier> { DefaultCharacterClassifier(appDataRepository = get()) }

    single<Json> { Json.Default }

    single {
        VocabCardResolver(
            vocabPracticeRepository = get(),
            appDataRepository = get()
        )
    }

}