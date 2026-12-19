package io.github.arseniishub.kanjidojo.core.user_data.database

import org.koin.core.module.Module
import io.github.arseniishub.kanjidojo.core.user_data.database.migration.UserDataDatabaseMigrationProvider
import io.github.arseniishub.kanjidojo.core.user_data.database.sqldelight.SqlDelightFsrsCardRepository
import io.github.arseniishub.kanjidojo.core.user_data.database.sqldelight.SqlDelightLetterPracticeRepository
import io.github.arseniishub.kanjidojo.core.user_data.database.sqldelight.SqlDelightReviewHistoryRepository
import io.github.arseniishub.kanjidojo.core.user_data.database.sqldelight.SqlDelightVocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.user_data.database.use_case.DefaultUpdateLocalDataTimestampUseCase
import io.github.arseniishub.kanjidojo.core.user_data.database.use_case.UpdateLocalDataTimestampUseCase

fun Module.addUserDataDatabaseDefinitions() {

    single<UserDataDatabaseContract.Manager> {
        DefaultUserDataDatabaseManager(
            databasePlatformHandler = get(),
            updateLocalDataTimestampUseCase = get()
        )
    }

    single<UserDataDatabaseContract.MigrationProvider> {
        UserDataDatabaseMigrationProvider(
            preferences = get(),
            appDataRepository = get(),
            observable = get()
        )
    }

    single<UserDataDatabaseContract.MigrationObservable> {
        DefaultMigrationObservable()
    }

    single<LetterPracticeRepository> {
        SqlDelightLetterPracticeRepository(
            databaseManager = get()
        )
    }

    single<VocabPracticeRepository> {
        SqlDelightVocabPracticeRepository(
            databaseManager = get()
        )
    }

    factory<UpdateLocalDataTimestampUseCase> {
        DefaultUpdateLocalDataTimestampUseCase(
            appPreferences = get(),
            timeUtils = get()
        )
    }

    single<FsrsCardRepository> {
        SqlDelightFsrsCardRepository(
            userDataDatabaseManager = get()
        )
    }

    single<ReviewHistoryRepository> {
        SqlDelightReviewHistoryRepository(
            userDataDatabaseManager = get()
        )
    }

}