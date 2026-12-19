package io.github.arseniishub.kanjidojo.core.user_data.database.use_case

import io.github.arseniishub.kanjidojo.core.time.TimeUtils
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract

interface UpdateLocalDataTimestampUseCase {
    suspend operator fun invoke()
}

class DefaultUpdateLocalDataTimestampUseCase(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val timeUtils: TimeUtils
) : UpdateLocalDataTimestampUseCase {

    override suspend fun invoke() {
        appPreferences.localDataTimestamp.set(timeUtils.now())
    }

}