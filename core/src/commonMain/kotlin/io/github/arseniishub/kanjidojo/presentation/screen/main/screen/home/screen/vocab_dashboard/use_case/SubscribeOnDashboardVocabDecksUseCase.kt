package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import io.github.arseniishub.kanjidojo.core.RefreshableData
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.refreshableDataFlow
import io.github.arseniishub.kanjidojo.core.srs.VocabSrsDeckProgress
import io.github.arseniishub.kanjidojo.core.srs.VocabSrsManager
import io.github.arseniishub.kanjidojo.core.time.TimeUtils
import io.github.arseniishub.kanjidojo.presentation.LifecycleState
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.VocabDeckDashboardItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.VocabDeckStudyProgress

interface SubscribeOnDashboardVocabDecksUseCase {
    operator fun invoke(
        lifecycleState: StateFlow<LifecycleState>
    ): Flow<RefreshableData<VocabDashboardScreenData>>
}

data class VocabDashboardScreenData(
    val decks: List<VocabDeckDashboardItem>,
    val dailyLimitEnabled: Boolean
)

class DefaultSubscribeOnDashboardVocabDecksUseCase(
    private val vocabSrsManager: VocabSrsManager,
    private val timeUtils: TimeUtils
) : SubscribeOnDashboardVocabDecksUseCase {

    override fun invoke(
        lifecycleState: StateFlow<LifecycleState>
    ): Flow<RefreshableData<VocabDashboardScreenData>> {
        return refreshableDataFlow(
            dataChangeFlow = vocabSrsManager.dataChangeFlow,
            lifecycleState = lifecycleState,
            valueProvider = { getUpdatedDecks() }
        )
    }

    private suspend fun getUpdatedDecks(): VocabDashboardScreenData {
        Logger.logMethod()
        val decksData = vocabSrsManager.getDecks()
        val decks = decksData.decks
        val now = timeUtils.now()
        return VocabDashboardScreenData(
            decks = decks.map {
                VocabDeckDashboardItem(
                    deckId = it.id,
                    title = it.title,
                    position = it.position,
                    elapsedSinceLastReview = it.lastReview?.let { now.minus(it) },
                    studyProgress = it.progressMap
                        .map { (practiceType, srsProgress) ->
                            ScreenVocabPracticeType.from(practiceType) to srsProgress.toStudyProgress()
                        }
                        .toMap()
                )
            },
            dailyLimitEnabled = decksData.dailyLimitEnabled
        )
    }

    private fun VocabSrsDeckProgress.toStudyProgress(): VocabDeckStudyProgress {
        return VocabDeckStudyProgress(
            all = itemsData.keys.toList(),
            completed = done,
            due = due,
            new = new,
            dailyNew = dailyNew,
            dailyDue = dailyDue
        )
    }

}