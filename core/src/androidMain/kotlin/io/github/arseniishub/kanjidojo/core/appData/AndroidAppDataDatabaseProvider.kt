package io.github.arseniishub.kanjidojo.core.appData

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.core.CustomVersionSqlSchema
import io.github.arseniishub.kanjidojo.core.appData.db.AppDataDatabase
import io.github.arseniishub.kanjidojo.core.logger.Logger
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
            getExistingDatabaseIfUpdated() ?: createNewDatabaseFromResources()
        }
    }

    // Freshness = SHA-256 of the bundled asset vs. the hash recorded when it was
    // last extracted. An unreadable bundled hash means "reuse" so a missing
    // sidecar can never trigger an extract loop.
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

    private suspend fun getExistingDatabaseIfUpdated(): AppDataDatabase? {
        val dbFile = context.getDatabasePath(APP_DATA_DATABASE_NAME)
        if (!dbFile.exists()) return null

        val result = createDriver(dbFile)

        if (result.wasUpgraded) {
            Logger.d("Database is outdated")
            result.driver.close()
            return null
        }

        return AppDataDatabase(result.driver)
    }

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun createNewDatabaseFromResources(): AppDataDatabase {
        val isDeleted = context.deleteDatabase(APP_DATA_DATABASE_NAME)
        Logger.d("isDeleted[$isDeleted]")

        val databaseResourcePath = Res.getUri("files/$APP_DATA_DATABASE_RESOURCE_NAME")
            .removePrefix("file:///android_asset/")
        Logger.d("databaseResourcePath[$databaseResourcePath]")

        val input = context.assets.open(databaseResourcePath)
        val dbFile = context.getDatabasePath(APP_DATA_DATABASE_NAME)
        val path = dbFile.toPath()
        withContext(Dispatchers.IO) { Files.copy(input, path, StandardCopyOption.REPLACE_EXISTING) }

        val bundledHash = readBundledAssetHash()
        withContext(Dispatchers.IO) { bundledHash?.let { assetHashFile(dbFile).writeText(it) } }

        val result = createDriver(dbFile)
        return AppDataDatabase(result.driver)
    }

    private data class DriverCreationResult(val driver: AndroidSqliteDriver, val wasUpgraded: Boolean)

    private suspend fun createDriver(dbFile: File): DriverCreationResult {
        val schema = CustomVersionSqlSchema(APP_DATA_DATABASE_VERSION, AppDataDatabase.Schema)
        var wasUpgraded = false
        val onDatabaseOpen = CompletableDeferred<Unit>()
        val driver = AndroidSqliteDriver(
            schema = schema,
            context = context,
            name = dbFile.name,
            callback = object : AndroidSqliteDriver.Callback(schema) {
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    super.onUpgrade(db, oldVersion, newVersion)
                    Logger.d("oldVersion[$oldVersion] newVersion[$newVersion]")
                    wasUpgraded = true
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    Logger.logMethod()
                    onDatabaseOpen.complete(Unit)
                }
            },
        )
        Logger.d("driver created")
        val version = driver.readUserVersion() // To trigger onOpen callback
        onDatabaseOpen.await()
        Logger.d("driver ready version[$version] wasUpgraded[$wasUpgraded]")
        return DriverCreationResult(driver, wasUpgraded)
    }
}
