package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.useCase

import io.github.arseniishub.kanjidojo.core.userData.database.LetterPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksSortRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.LettersDashboardScreenContract

class LettersDashboardUpdateSortUseCase(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val practiceRepository: LetterPracticeRepository,
) : LettersDashboardScreenContract.UpdateSortUseCase {

    override suspend fun update(data: DecksSortRequestData) {
        appPreferences.letterDashboardSortByTime.set(data.sortByTime)
        practiceRepository.updateDeckPositions(
            deckIdToPositionMap = data.reorderedList.reversed()
                .mapIndexed { index, item -> item.deckId to index }
                .toMap(),
        )
    }
}
