package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard.use_case

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import io.github.arseniishub.kanjidojo.core.RefreshableData
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.refreshableDataFlow
import io.github.arseniishub.kanjidojo.core.srs.LetterPracticeType
import io.github.arseniishub.kanjidojo.core.srs.LetterSrsDeckProgress
import io.github.arseniishub.kanjidojo.core.srs.LetterSrsManager
import io.github.arseniishub.kanjidojo.core.time.TimeUtils
import io.github.arseniishub.kanjidojo.presentation.LifecycleState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.LetterDeckDashboardItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboard_common.LetterDeckStudyProgress
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard.LettersDashboardScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.letters_dashboard.LettersDashboardScreenData

class LettersDashboardLoadDataUseCase(
    private val srsManager: LetterSrsManager,
    private val timeUtils: TimeUtils,
) : LettersDashboardScreenContract.LoadDataUseCase {

    override fun load(
        lifecycleState: StateFlow<LifecycleState>
    ): Flow<RefreshableData<LettersDashboardScreenData>> {
        return refreshableDataFlow(
            dataChangeFlow = srsManager.dataChangeFlow,
            lifecycleState = lifecycleState,
            valueProvider = { getUpdatedScreenData() }
        )
    }

    private suspend fun getUpdatedScreenData(): LettersDashboardScreenData {
        Logger.logMethod()
        val srsDecksData = srsManager.getDecks()
        val currentInstant = timeUtils.now()
        return LettersDashboardScreenData(
            items = srsDecksData.decks.map { deck ->
                val writingProgress = deck.progressMap
                    .getValue(LetterPracticeType.Writing)
                    .toPracticeStudyProgress()
                val readingProgress = deck.progressMap
                    .getValue(LetterPracticeType.Reading)
                    .toPracticeStudyProgress()
                LetterDeckDashboardItem(
                    deckId = deck.id,
                    title = deck.title,
                    position = deck.position,
                    elapsedSinceLastReview = deck.lastReview?.let { currentInstant - it },
                    writingProgress = writingProgress,
                    readingProgress = readingProgress
                )
            },
            dailyLimitEnabled = srsDecksData.dailyLimitEnabled
        )
    }

    private fun LetterSrsDeckProgress.toPracticeStudyProgress(): LetterDeckStudyProgress {
        return LetterDeckStudyProgress(
            all = itemsData.keys.toList(),
            completed = done,
            due = due,
            new = new,
            dailyNew = dailyNew,
            dailyDue = dailyDue
        )
    }

}
