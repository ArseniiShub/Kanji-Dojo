package io.github.arseniishub.kanjidojo.core.user_data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.copyTo
import io.ktor.utils.io.streams.asByteWriteChannel
import io.github.arseniishub.kanjidojo.core.file.PlatformFile
import io.github.arseniishub.kanjidojo.core.getUserDataDirectory
import io.github.arseniishub.kanjidojo.core.readUserVersion
import io.github.arseniishub.kanjidojo.core.user_data.database.DatabaseConnection
import io.github.arseniishub.kanjidojo.core.user_data.database.UserDataDatabaseContract
import io.github.arseniishub.kanjidojo.core.user_data.db.UserDataDatabase
import java.io.File

class JvmUserDataDatabasePlatformHandler(
    private val migrationProvider: UserDataDatabaseContract.MigrationProvider
) : UserDataDatabaseContract.PlatformHandler {

    companion object {
        private const val DEFAULT_DB_NAME = "user_data.sqlite"
    }

    override suspend fun newConnection(): DatabaseConnection {
        val databaseFile = getDBFile()
        databaseFile.parentFile.mkdirs()
        val jdbcPath = "jdbc:sqlite:${databaseFile.absolutePath}"
        val driver = JdbcSqliteDriver(jdbcPath)
        if (!databaseFile.exists()) {
            UserDataDatabase.Schema.create(driver)
        } else {
            UserDataDatabase.Schema.migrate(
                driver,
                driver.readUserVersion(),
                UserDataDatabase.Schema.version,
                *migrationProvider()
            )
        }
        return DatabaseConnection(
            sqlDriver = driver,
            database = UserDataDatabase(driver)
        )
    }

    override fun getDatabaseAsFile(): PlatformFile {
        return PlatformFile(getDBFile())
    }

    override suspend fun replaceDatabaseFile(content: ByteReadChannel) {
        getDBFile().outputStream().use {
            val writeChannel = it.asByteWriteChannel()
            content.copyTo(writeChannel)
            writeChannel.flushAndClose()
        }
    }

    private fun getDBFile(): File {
        val userDataDirectory = getUserDataDirectory()
        return File(userDataDirectory, DEFAULT_DB_NAME)
    }

}
