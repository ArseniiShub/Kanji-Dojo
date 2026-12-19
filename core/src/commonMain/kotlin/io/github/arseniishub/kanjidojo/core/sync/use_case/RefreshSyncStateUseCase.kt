package io.github.arseniishub.kanjidojo.core.sync.use_case

import io.github.arseniishub.kanjidojo.core.ApiRequestIssue
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.sync.CurrentSyncDataVersion
import io.github.arseniishub.kanjidojo.core.sync.SyncDataDiffType
import io.github.arseniishub.kanjidojo.core.sync.drive.DriveSyncApi
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesSyncDataInfo


interface RefreshSyncStateUseCase {
    suspend operator fun invoke(): SyncStateRefreshResult
}


sealed interface SyncStateRefreshResult {

    data class NoRemoteData(
        val localDataInfo: PreferencesSyncDataInfo
    ) : SyncStateRefreshResult

    data class WithRemoteData(
        val diffType: SyncDataDiffType,
        val localDataInfo: PreferencesSyncDataInfo,
        val cachedDataInfo: PreferencesSyncDataInfo?,
        val remoteDataInfo: PreferencesSyncDataInfo
    ) : SyncStateRefreshResult

    data class Error(
        val issue: ApiRequestIssue
    ) : SyncStateRefreshResult

}


class DefaultRefreshSyncStateUseCase(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val getLocalSyncDataInfoUseCase: GetLocalSyncDataInfoUseCase,
    private val driveSyncApi: DriveSyncApi
) : RefreshSyncStateUseCase {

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
            dataTimestamp = remoteSyncDataInfo.dataTimestamp
        )
        val cachedRemoteSyncDataInfo = appPreferences.lastSyncedDataInfo.get()

        fun isEqual() = remoteDataInfo == localSyncDataInfo

        fun isRemoteNotSupported() = remoteDataInfo.dataVersion > CurrentSyncDataVersion

        fun isRemoteNewer() = remoteDataInfo.dataId == localSyncDataInfo.dataId &&
                cachedRemoteSyncDataInfo == localSyncDataInfo &&
                remoteDataInfo.dataVersion == localSyncDataInfo.dataVersion &&
                run {
                    val remoteTimestamp = remoteDataInfo.dataTimestamp ?: return@run false
                    val localTimestamp = localSyncDataInfo.dataTimestamp ?: return@run false
                    remoteTimestamp > localTimestamp
                }

        fun isRemoteDataChangedSinceLastSync() = cachedRemoteSyncDataInfo
            ?.equals(remoteDataInfo) == false

        fun isLocalNewer() = remoteDataInfo.dataId == localSyncDataInfo.dataId && run {
            if (remoteDataInfo.dataVersion != localSyncDataInfo.dataVersion) {
                return@run localSyncDataInfo.dataVersion > remoteDataInfo.dataVersion
            }
            val remoteTimestamp = remoteDataInfo.dataTimestamp ?: return@run false
            val localTimestamp = localSyncDataInfo.dataTimestamp ?: return@run false
            localTimestamp > remoteTimestamp
        }

        val diffType = when {
            isEqual() -> SyncDataDiffType.Equal
            isRemoteNotSupported() -> SyncDataDiffType.RemoteUnsupported
            isRemoteNewer() -> SyncDataDiffType.RemoteNewer
            isRemoteDataChangedSinceLastSync() -> SyncDataDiffType.Incompatible
            isLocalNewer() -> SyncDataDiffType.LocalNewer
            else -> SyncDataDiffType.Incompatible
        }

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

}