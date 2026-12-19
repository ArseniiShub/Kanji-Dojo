package io.github.arseniishub.kanjidojo.core.sync.useCase

import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesSyncDataInfo
import io.github.arseniishub.kanjidojo.core.userData.db.UserDataDatabase
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract

interface GetLocalSyncDataInfoUseCase {
    suspend operator fun invoke(): PreferencesSyncDataInfo
}

class DefaultGetLocalSyncDataInfoUseCase(
    private val appPreferences: PreferencesContract.AppPreferences
) : GetLocalSyncDataInfoUseCase {

    override suspend fun invoke(): PreferencesSyncDataInfo {
        return PreferencesSyncDataInfo(
            dataId = appPreferences.localDataId.get(),
            dataVersion = UserDataDatabase.Schema.version,
            dataTimestamp = appPreferences.localDataTimestamp.get()?.toEpochMilliseconds()
        )
    }

}