package io.github.arseniishub.kanjidojo.core.appData

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.core.appData.db.AppDataDatabase
import io.github.arseniishub.kanjidojo.core.readUserVersion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

private const val APP_DATA_DATABASE_NAME = "kanji_data"

class AndroidAppDataDatabaseProvider(private val context: Context) : AppDataDatabaseProvider {

    private val coroutineScope = CoroutineScope(context = Dispatchers.IO)

    override fun provideAsync(): Deferred<AppDataDatabase> = coroutineScope.async {
        if (needsReextract()) {
            createNewDatabaseFromResources()
        } else {
            openExistingDatabase()
        }
    }

    private fun needsReextract(): Boolean {
        val dbFile = context.getDatabasePath(APP_DATA_DATABASE_NAME)
        if (!dbFile.exists()) return true
        val bundledHash = readBundledAssetHash() ?: return false
        val localHash = assetHashFile(dbFile).takeIf { it.exists() }?.readText()?.trim()
        return localHash != bundledHash
    }

    private fun assetHashFile(dbFile: File): File = File(dbFile.parentFile, "${dbFile.name}.sha256")

    @OptIn(ExperimentalResourceApi::class)
    private fun readBundledAssetHash(): String? = runCatching {
        val path = Res.getUri("files/$APP_DATA_DATABASE_HASH_RESOURCE_NAME")
            .removePrefix("file:///android_asset/")
        context.assets.open(path).use { it.readBytes().decodeToString().trim() }
    }.getOrNull()

    private suspend fun openExistingDatabase(): AppDataDatabase {
        val dbFile = context.getDatabasePath(APP_DATA_DATABASE_NAME)
        return AppDataDatabase(createDriver(dbFile))
    }

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun createNewDatabaseFromResources(): AppDataDatabase {
        context.deleteDatabase(APP_DATA_DATABASE_NAME)

        val databaseResourcePath = Res.getUri("files/$APP_DATA_DATABASE_RESOURCE_NAME")
            .removePrefix("file:///android_asset/")

        val input = context.assets.open(databaseResourcePath)
        val dbFile = context.getDatabasePath(APP_DATA_DATABASE_NAME)
        val path = dbFile.toPath()
        withContext(Dispatchers.IO) { Files.copy(input, path, StandardCopyOption.REPLACE_EXISTING) }

        val bundledHash = readBundledAssetHash()
        withContext(Dispatchers.IO) { bundledHash?.let { assetHashFile(dbFile).writeText(it) } }

        return AppDataDatabase(createDriver(dbFile))
    }

    private suspend fun createDriver(dbFile: File): AndroidSqliteDriver {
        val schema = object : SqlSchema<QueryResult.Value<Unit>> by AppDataDatabase.Schema {
            override val version: Long = 0
        }
        val onDatabaseOpen = CompletableDeferred<Unit>()
        val driver = AndroidSqliteDriver(
            schema = schema,
            context = context,
            name = dbFile.name,
            callback = object : AndroidSqliteDriver.Callback(schema) {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    onDatabaseOpen.complete(Unit)
                }
            },
        )
        driver.readUserVersion() // To trigger onOpen callback
        onDatabaseOpen.await()
        return driver
    }
}
