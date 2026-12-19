package io.github.arseniishub.kanjidojo.core.userData.database

import io.github.arseniishub.kanjidojo.core.userData.database.migration.UserDataDatabaseMigrationProvider
import io.github.arseniishub.kanjidojo.core.userData.database.sqldelight.SqlDelightFsrsCardRepository
import io.github.arseniishub.kanjidojo.core.userData.database.sqldelight.SqlDelightLetterPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.database.sqldelight.SqlDelightReviewHistoryRepository
import io.github.arseniishub.kanjidojo.core.userData.database.sqldelight.SqlDelightVocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.database.useCase.DefaultUpdateLocalDataTimestampUseCase
import io.github.arseniishub.kanjidojo.core.userData.database.useCase.UpdateLocalDataTimestampUseCase
import org.koin.core.module.Module

fun Module.addUserDataDatabaseDefinitions() {
    single<UserDataDatabaseContract.Manager> {
        DefaultUserDataDatabaseManager(
            databasePlatformHandler = get(),
            updateLocalDataTimestampUseCase = get(),
        )
    }

    single<UserDataDatabaseContract.MigrationProvider> {
        UserDataDatabaseMigrationProvider(
            preferences = get(),
            appDataRepository = get(),
            observable = get(),
        )
    }

    single<UserDataDatabaseContract.MigrationObservable> {
        DefaultMigrationObservable()
    }

    single<LetterPracticeRepository> {
        SqlDelightLetterPracticeRepository(
            databaseManager = get(),
        )
    }

    single<VocabPracticeRepository> {
        SqlDelightVocabPracticeRepository(
            databaseManager = get(),
        )
    }

    factory<UpdateLocalDataTimestampUseCase> {
        DefaultUpdateLocalDataTimestampUseCase(
            appPreferences = get(),
            timeUtils = get(),
        )
    }

    single<FsrsCardRepository> {
        SqlDelightFsrsCardRepository(
            userDataDatabaseManager = get(),
        )
    }

    single<ReviewHistoryRepository> {
        SqlDelightReviewHistoryRepository(
            userDataDatabaseManager = get(),
        )
    }
}
