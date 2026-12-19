package io.github.arseniishub.kanjidojo.core.sync.useCase

import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.backup.BackupManager
import io.github.arseniishub.kanjidojo.core.file.PlatformFileHandler
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.sync.SyncBackupFileProvider
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveSyncApi
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveUploadResult
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.ktor.utils.io.toByteArray

interface UploadSyncDataUseCase {
    suspend operator fun invoke(): UploadSyncDataResult
}

sealed interface UploadSyncDataResult {
    object Success : UploadSyncDataResult
    data class Fail(val issue: ApiRequestIssue) : UploadSyncDataResult
}

class DefaultUploadSyncDataUseCase(
    private val getLocalSyncDataInfoUseCase: GetLocalSyncDataInfoUseCase,
    private val appPreferences: PreferencesContract.AppPreferences,
    private val driveSyncApi: DriveSyncApi,
    private val syncBackupFileProvider: SyncBackupFileProvider,
    private val platformFileHandler: PlatformFileHandler,
    private val backupManager: BackupManager,
) : UploadSyncDataUseCase {

    override suspend fun invoke(): UploadSyncDataResult {
        Logger.logMethod()
        val backupFile = syncBackupFileProvider()
        return runCatching {
            val localSyncDataInfo = getLocalSyncDataInfoUseCase()
            backupManager.backupTo(backupFile)

            val bytes = platformFileHandler.read(backupFile).toByteArray()
            val uploadResult = driveSyncApi.upload(
                bytes = bytes,
                info = localSyncDataInfo,
            )

            when (uploadResult) {
                is DriveUploadResult.Success -> Unit
                is DriveUploadResult.Fail -> error(uploadResult.message)
            }

            platformFileHandler.delete(backupFile)

            appPreferences.lastSyncedDataInfo.set(localSyncDataInfo)

            UploadSyncDataResult.Success
        }.getOrElse {
            platformFileHandler.delete(backupFile)
            UploadSyncDataResult.Fail(issue = ApiRequestIssue.classify(it))
        }
    }
}
