package io.github.arseniishub.kanjidojo.core.sync.useCase

import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.HttpResponseException
import io.github.arseniishub.kanjidojo.core.backup.BackupManager
import io.github.arseniishub.kanjidojo.core.file.PlatformFileHandler
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.sync.SyncBackupFileProvider
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveSyncApi
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesSyncDataInfo
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel

interface ApplyRemoteSyncDataUseCase {
    suspend operator fun invoke(): ApplySyncResult
}

sealed interface ApplySyncResult {
    data object Success : ApplySyncResult
    data class Fail(val issue: ApiRequestIssue) : ApplySyncResult
}

class DefaultApplyRemoteSyncDataUseCase(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val driveSyncApi: DriveSyncApi,
    private val syncBackupFileProvider: SyncBackupFileProvider,
    private val platformFileHandler: PlatformFileHandler,
    private val backupManager: BackupManager,
) : ApplyRemoteSyncDataUseCase {

    override suspend fun invoke(): ApplySyncResult {
        Logger.logMethod()

        val syncBackupFile = syncBackupFileProvider()

        val result = runCatching {
            val downloaded = driveSyncApi.download()
                ?: throw HttpResponseException(HttpStatusCode.NotFound, "Remote file disappeared")

            platformFileHandler.write(syncBackupFile, ByteReadChannel(downloaded.bytes))

            backupManager.restoreFrom(syncBackupFile)

            appPreferences.lastSyncedDataInfo.set(
                downloaded.info?.let {
                    PreferencesSyncDataInfo(
                        dataId = it.dataId,
                        dataVersion = it.dataVersion,
                        dataTimestamp = it.dataTimestamp,
                    )
                },
            )

            ApplySyncResult.Success
        }.getOrElse {
            ApplySyncResult.Fail(ApiRequestIssue.classify(it))
        }

        platformFileHandler.delete(syncBackupFile)

        return result
    }
}
