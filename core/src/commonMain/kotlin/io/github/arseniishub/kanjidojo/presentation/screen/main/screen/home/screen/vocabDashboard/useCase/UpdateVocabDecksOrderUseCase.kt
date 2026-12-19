package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase

import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksSortRequestData

interface UpdateVocabDecksOrderUseCase {
    suspend fun update(data: DecksSortRequestData)
}

class DefaultUpdateVocabDecksOrderUseCase(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val practiceRepository: VocabPracticeRepository,
) : UpdateVocabDecksOrderUseCase {

    override suspend fun update(data: DecksSortRequestData) {
        appPreferences.vocabDashboardSortByTime.set(data.sortByTime)
        practiceRepository.updateDeckPositions(
            deckIdToPositionMap = data.reorderedList.reversed()
                .mapIndexed { index, item -> item.deckId to index }
                .toMap(),
        )
    }
}
