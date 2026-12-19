package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case

import io.github.arseniishub.kanjidojo.core.user_data.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.DecksMergeRequestData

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