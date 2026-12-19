package io.github.arseniishub.kanjidojo.core.sync.use_case

import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesSyncDataInfo
import io.github.arseniishub.kanjidojo.core.user_data.db.UserDataDatabase
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract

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