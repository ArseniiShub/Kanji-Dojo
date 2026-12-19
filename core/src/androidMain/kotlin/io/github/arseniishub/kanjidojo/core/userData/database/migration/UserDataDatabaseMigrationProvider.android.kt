package io.github.arseniishub.kanjidojo.core.userData.database.migration

import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.runBlocking

actual fun SqlDriver.migrationScope(block: suspend () -> Unit) {
    runBlocking { block() }
}
