package io.github.arseniishub.kanjidojo.core.sync.useCase

import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.sync.CurrentSyncDataVersion
import io.github.arseniishub.kanjidojo.core.sync.SyncDataDiffType
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveSyncApi
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesSyncDataInfo

interface RefreshSyncStateUseCase {
    suspend operator fun invoke(): SyncStateRefreshResult
}

sealed interface SyncStateRefreshResult {

    data class NoRemoteData(val localDataInfo: PreferencesSyncDataInfo) : SyncStateRefreshResult

    data class WithRemoteData(
        val diffType: SyncDataDiffType,
        val localDataInfo: PreferencesSyncDataInfo,
        val cachedDataInfo: PreferencesSyncDataInfo?,
        val remoteDataInfo: PreferencesSyncDataInfo,
    ) : SyncStateRefreshResult

    data class Error(val issue: ApiRequestIssue) : SyncStateRefreshResult
}

class DefaultRefreshSyncStateUseCase(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val getLocalSyncDataInfoUseCase: GetLocalSyncDataInfoUseCase,
    private val driveSyncApi: DriveSyncApi,
) : RefreshSyncStateUseCase {

    @Suppress("TooGenericExceptionCaught")
    override suspend fun invoke(): SyncStateRefreshResult {
        Logger.logMethod()

        val remoteSyncDataInfo = try {
            driveSyncApi.remoteInfo()
        } catch (e: Throwable) {
            return SyncStateRefreshResult.Error(ApiRequestIssue.classify(e))
        }

        val localSyncDataInfo = getLocalSyncDataInfoUseCase()

        if (remoteSyncDataInfo == null) {
            return SyncStateRefreshResult.NoRemoteData(localSyncDataInfo)
        }

        val remoteDataInfo = PreferencesSyncDataInfo(
            dataId = remoteSyncDataInfo.dataId,
            dataVersion = remoteSyncDataInfo.dataVersion,
            dataTimestamp = remoteSyncDataInfo.dataTimestamp,
        )
        val cachedRemoteSyncDataInfo = appPreferences.lastSyncedDataInfo.get()

        val diffType = resolveDiffType(remoteDataInfo, localSyncDataInfo, cachedRemoteSyncDataInfo)

        if (diffType == SyncDataDiffType.Equal) {
            appPreferences.lastSyncedDataInfo.set(localSyncDataInfo)
        }

        return SyncStateRefreshResult.WithRemoteData(
            diffType = diffType,
            localDataInfo = localSyncDataInfo,
            cachedDataInfo = cachedRemoteSyncDataInfo,
            remoteDataInfo = remoteDataInfo,
        )
    }

    private fun resolveDiffType(
        remoteDataInfo: PreferencesSyncDataInfo,
        localSyncDataInfo: PreferencesSyncDataInfo,
        cachedRemoteSyncDataInfo: PreferencesSyncDataInfo?,
    ): SyncDataDiffType = when {
        remoteDataInfo == localSyncDataInfo -> SyncDataDiffType.Equal
        remoteDataInfo.dataVersion > CurrentSyncDataVersion -> SyncDataDiffType.RemoteUnsupported
        isRemoteNewer(remoteDataInfo, localSyncDataInfo, cachedRemoteSyncDataInfo) -> SyncDataDiffType.RemoteNewer
        cachedRemoteSyncDataInfo?.equals(remoteDataInfo) == false -> SyncDataDiffType.Incompatible
        isLocalNewer(remoteDataInfo, localSyncDataInfo) -> SyncDataDiffType.LocalNewer
        else -> SyncDataDiffType.Incompatible
    }

    private fun isRemoteNewer(
        remoteDataInfo: PreferencesSyncDataInfo,
        localSyncDataInfo: PreferencesSyncDataInfo,
        cachedRemoteSyncDataInfo: PreferencesSyncDataInfo?,
    ): Boolean = remoteDataInfo.dataId == localSyncDataInfo.dataId &&
        cachedRemoteSyncDataInfo == localSyncDataInfo &&
        remoteDataInfo.dataVersion == localSyncDataInfo.dataVersion &&
        isRemoteTimestampNewer(remoteDataInfo, localSyncDataInfo)

    private fun isLocalNewer(
        remoteDataInfo: PreferencesSyncDataInfo,
        localSyncDataInfo: PreferencesSyncDataInfo,
    ): Boolean {
        if (remoteDataInfo.dataId != localSyncDataInfo.dataId) return false
        if (remoteDataInfo.dataVersion != localSyncDataInfo.dataVersion) {
            return localSyncDataInfo.dataVersion > remoteDataInfo.dataVersion
        }
        return isLocalTimestampNewer(remoteDataInfo, localSyncDataInfo)
    }

    private fun isRemoteTimestampNewer(
        remoteDataInfo: PreferencesSyncDataInfo,
        localSyncDataInfo: PreferencesSyncDataInfo,
    ): Boolean {
        val remoteTimestamp = remoteDataInfo.dataTimestamp ?: return false
        val localTimestamp = localSyncDataInfo.dataTimestamp ?: return false
        return remoteTimestamp > localTimestamp
    }

    private fun isLocalTimestampNewer(
        remoteDataInfo: PreferencesSyncDataInfo,
        localSyncDataInfo: PreferencesSyncDataInfo,
    ): Boolean {
        val remoteTimestamp = remoteDataInfo.dataTimestamp ?: return false
        val localTimestamp = localSyncDataInfo.dataTimestamp ?: return false
        return localTimestamp > remoteTimestamp
    }
}
