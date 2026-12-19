package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard.use_case

import io.github.arseniishub.kanjidojo.core.user_data.database.LetterPracticeRepository
import io.github.arseniishub.kanjidojo.core.user_data.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.DecksSortRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard.LettersDashboardScreenContract

class LettersDashboardUpdateSortUseCase(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val practiceRepository: LetterPracticeRepository
) : LettersDashboardScreenContract.UpdateSortUseCase {

    override suspend fun update(data: DecksSortRequestData) {
        appPreferences.letterDashboardSortByTime.set(data.sortByTime)
        practiceRepository.updateDeckPositions(
            deckIdToPositionMap = data.reorderedList.reversed()
                .mapIndexed { index, item -> item.deckId to index }
                .toMap()
        )
    }

}