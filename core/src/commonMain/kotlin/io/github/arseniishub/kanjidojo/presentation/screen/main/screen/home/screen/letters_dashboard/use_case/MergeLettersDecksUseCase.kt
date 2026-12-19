package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard.use_case

import io.github.arseniishub.kanjidojo.core.user_data.database.LetterPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.DecksMergeRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard.LettersDashboardScreenContract

class MergeLettersDecksUseCase(
    private val repository: LetterPracticeRepository
) : LettersDashboardScreenContract.MergeDecksUseCase {

    override suspend operator fun invoke(data: DecksMergeRequestData) {
        repository.createDeckAndMerge(data.title, data.deckIds)
    }

}