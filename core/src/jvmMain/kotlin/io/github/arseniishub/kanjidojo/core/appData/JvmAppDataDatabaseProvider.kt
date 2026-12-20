package io.github.arseniishub.kanjidojo.core.appData

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.core.appData.db.AppDataDatabase
import io.github.arseniishub.kanjidojo.core.getUserDataDirectory
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.ktor.http.decodeURLPart
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import org.jetbrains.compose.resources.ExperimentalResourceApi
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class JvmAppDataDatabaseProvider(dispatcher: CoroutineDispatcher = Dispatchers.IO) : AppDataDatabaseProvider {

    private val context = CoroutineScope(dispatcher)

    @OptIn(ExperimentalResourceApi::class)
    override fun provideAsync(): Deferred<AppDataDatabase> = context.async {
        val databaseDirectory = getUserDataDirectory()
        databaseDirectory.mkdirs()
        val databaseFile = File(databaseDirectory, "kanji_data.sqlite")
        val hashFile = File(databaseDirectory, "${databaseFile.name}.sha256")

        // Freshness = SHA-256 of the bundled asset vs. the hash recorded when it
        // was last extracted. An unreadable bundled hash means "reuse" so a
        // missing sidecar can never trigger an extract loop.
        val bundledHash = readBundledAssetHash()
        val needsReextract = if (!databaseFile.exists()) {
            true
        } else if (bundledHash == null) {
            false
        } else {
            val localHash = if (hashFile.exists()) hashFile.readText().trim() else null
            localHash != bundledHash
        }

        if (needsReextract) {
            Logger.d("dict asset stale or missing, re-extracting")
            copyDatabaseFromResources(databaseFile)
            bundledHash?.let { hashFile.writeText(it) }
        }

        AppDataDatabase(newDriverConnection(databaseFile))
    }

    private fun newDriverConnection(databaseFile: File): SqlDriver =
        JdbcSqliteDriver("jdbc:sqlite:${databaseFile.absolutePath}")

    @OptIn(ExperimentalResourceApi::class)
    private fun copyDatabaseFromResources(destination: File) {
        openResourceStream(APP_DATA_DATABASE_RESOURCE_NAME)?.use {
            Files.copy(it, destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun readBundledAssetHash(): String? = runCatching {
        openResourceStream(APP_DATA_DATABASE_HASH_RESOURCE_NAME)
            ?.use { it.readBytes().decodeToString().trim() }
    }.getOrNull()

    @OptIn(ExperimentalResourceApi::class)
    private fun openResourceStream(resourceFileName: String) = Res.getUri("files/$resourceFileName")
        .decodeURLPart()
        .let { uri ->
            when {
                uri.startsWith("jar") -> {
                    val pathInsideJar = uri.substring(uri.lastIndexOf("composeResources"))
                    ClassLoader.getSystemResourceAsStream(pathInsideJar)
                }

                else -> {
                    File(URI(uri)).inputStream()
                }
            }
        }
}
