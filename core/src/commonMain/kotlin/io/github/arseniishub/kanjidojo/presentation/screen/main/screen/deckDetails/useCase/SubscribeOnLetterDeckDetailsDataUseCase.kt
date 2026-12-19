package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.useCase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import io.github.arseniishub.kanjidojo.core.RefreshableData
import io.github.arseniishub.kanjidojo.core.appData.AppDataRepository
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.refreshableDataFlow
import io.github.arseniishub.kanjidojo.core.srs.LetterPracticeType
import io.github.arseniishub.kanjidojo.core.srs.LetterSrsDeck
import io.github.arseniishub.kanjidojo.core.srs.LetterSrsManager
import io.github.arseniishub.kanjidojo.core.srs.SrsCardData
import io.github.arseniishub.kanjidojo.presentation.LifecycleState
import io.github.arseniishub.kanjidojo.presentation.common.ScreenLetterPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.DeckDetailsScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckDetails.data.PracticeItemSummary
import kotlin.coroutines.CoroutineContext
import kotlin.time.measureTime

interface SubscribeOnDeckDetailsDataUseCase {
    operator fun invoke(
        configuration: DeckDetailsScreenConfiguration.LetterDeck,
        lifecycleState: StateFlow<LifecycleState>
    ): Flow<RefreshableData<DeckDetailsData.LetterDeckData>>
}

class DefaultSubscribeOnDeckDetailsDataUseCase(
    private val letterSrsManager: LetterSrsManager,
    private val appDataRepository: AppDataRepository,
    private val coroutineContext: CoroutineContext = Dispatchers.IO
) : SubscribeOnDeckDetailsDataUseCase {

    override operator fun invoke(
        configuration: DeckDetailsScreenConfiguration.LetterDeck,
        lifecycleState: StateFlow<LifecycleState>,
    ): Flow<RefreshableData<DeckDetailsData.LetterDeckData>> {
        val deckId = configuration.deckId
        return refreshableDataFlow(
            dataChangeFlow = letterSrsManager.dataChangeFlow,
            lifecycleState = lifecycleState,
            valueProvider = {
                var data: DeckDetailsData.LetterDeckData
                val timeToRefreshData = measureTime { data = getUpdatedData(deckId) }
                Logger.d("timeToRefreshData[$timeToRefreshData]")
                data
            }
        )
    }

    private suspend fun getUpdatedData(
        deckId: Long
    ): DeckDetailsData.LetterDeckData = withContext(coroutineContext) {
        Logger.logMethod()

        val deck: LetterSrsDeck
        val writingMap: Map<String, SrsCardData>
        val readingMap: Map<String, SrsCardData>

        val timeToGetDeckInfo = measureTime {
            deck = letterSrsManager.getDeck(deckId)
            writingMap = deck.progressMap.getValue(LetterPracticeType.Writing).itemsData
            readingMap = deck.progressMap.getValue(LetterPracticeType.Reading).itemsData
        }
        Logger.d("timeToGetDeckInfo[$timeToGetDeckInfo]")

        val timeZone = TimeZoneContext.System.currentTimeZone()

        val items = deck.items.mapIndexed { index, character ->

            val writingCardData = writingMap.getValue(character)
            val writingSummary = PracticeItemSummary(
                firstReviewDate = writingCardData.firstReview?.toLocalDateTime(timeZone),
                lastReviewDate = writingCardData.lastReview?.toLocalDateTime(timeZone),
                expectedReviewDate = writingCardData.expectedReviewDate,
                lapses = writingCardData.lapses,
                repeats = writingCardData.repeats,
                srsItemStatus = writingCardData.status
            )

            val readingCardData = readingMap.getValue(character)
            val readingSummary = PracticeItemSummary(
                firstReviewDate = readingCardData.firstReview?.toLocalDateTime(timeZone),
                lastReviewDate = readingCardData.lastReview?.toLocalDateTime(timeZone),
                expectedReviewDate = readingCardData.expectedReviewDate,
                lapses = readingCardData.lapses,
                repeats = readingCardData.repeats,
                srsItemStatus = readingCardData.status
            )

            DeckDetailsItemData.LetterData(
                character = character,
                positionInPractice = index,
                frequency = appDataRepository.getData(character)?.frequency,
                summaryMap = mapOf(
                    ScreenLetterPracticeType.Writing to writingSummary,
                    ScreenLetterPracticeType.Reading to readingSummary
                )
            )
        }

        DeckDetailsData.LetterDeckData(
            deckTitle = deck.title,
            items = items,
            sharableDeckData = items.joinToString("") { it.character }
        )

    }

}