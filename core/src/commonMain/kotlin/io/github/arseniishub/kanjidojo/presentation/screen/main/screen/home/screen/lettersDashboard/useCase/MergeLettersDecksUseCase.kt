package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.useCase

import io.github.arseniishub.kanjidojo.core.userData.database.LetterPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksMergeRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.lettersDashboard.LettersDashboardScreenContract

class MergeLettersDecksUseCase(
    private val repository: LetterPracticeRepository
) : LettersDashboardScreenContract.MergeDecksUseCase {

    override suspend operator fun invoke(data: DecksMergeRequestData) {
        repository.createDeckAndMerge(data.title, data.deckIds)
    }

}