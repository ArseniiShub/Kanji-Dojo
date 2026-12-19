package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase

import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksMergeRequestData

interface MergeVocabDecksUseCase {
    suspend operator fun invoke(data: DecksMergeRequestData)
}

class DefaultMergeVocabDecksUseCase(
    private val repository: VocabPracticeRepository
) : MergeVocabDecksUseCase {

    override suspend operator fun invoke(data: DecksMergeRequestData) {
        repository.mergeDecks(data.title, data.deckIds)
    }

}