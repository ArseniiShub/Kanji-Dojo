package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import io.github.arseniishub.kanjidojo.core.srs.SrsCardRepository
import io.github.arseniishub.kanjidojo.core.srs.SrsScheduler
import io.github.arseniishub.kanjidojo.core.time.TimeUtils
import io.github.arseniishub.kanjidojo.core.userData.database.ReviewHistoryRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.BasePracticeQueue
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.PracticeAnswers
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.PracticeQueue
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeQueueItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeQueueItemDescriptor
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeQueueState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeSummaryItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase.GetLetterPracticeQueueItemDataUseCase

typealias LetterPracticeQueue = PracticeQueue<LetterPracticeQueueState, LetterPracticeQueueItemDescriptor>
typealias BaseLetterPracticeQueue = BasePracticeQueue<LetterPracticeQueueState, LetterPracticeQueueItemDescriptor, LetterPracticeQueueItem, LetterPracticeSummaryItem>

class DefaultLetterPracticeQueue(
    private val coroutineScope: CoroutineScope,
    timeUtils: TimeUtils,
    srsCardRepository: SrsCardRepository,
    reviewHistoryRepository: ReviewHistoryRepository,
    srsScheduler: SrsScheduler,
    private val getQueueItemDataUseCase: GetLetterPracticeQueueItemDataUseCase
) : BaseLetterPracticeQueue(
    practiceScope = coroutineScope,
    timeUtils = timeUtils,
    srsScheduler = srsScheduler,
    srsCardRepository = srsCardRepository,
    reviewHistoryRepository = reviewHistoryRepository
), LetterPracticeQueue {

    override suspend fun LetterPracticeQueueItemDescriptor.toQueueItem(): LetterPracticeQueueItem {
        val srsCardKey = practiceType.toSrsKey(character)
        return LetterPracticeQueueItem(
            descriptor = this,
            srsCardKey = srsCardKey,
            srsCard = srsCardRepository.get(srsCardKey) ?: srsScheduler.newCard(),
            deckId = deckId,
            repeats = 0,
            totalMistakes = 0,
            data = coroutineScope.async(
                context = Dispatchers.IO,
                start = CoroutineStart.LAZY
            ) {
                getQueueItemDataUseCase(this@toQueueItem, coroutineScope)
            }
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun createSummaryItem(
        queueItem: LetterPracticeQueueItem,
        totalReviews: Deferred<Int>
    ): LetterPracticeSummaryItem {
        return when (val data = queueItem.data.getCompleted()) {
            is LetterPracticeItemData.WritingData -> {
                LetterPracticeSummaryItem.Writing(
                    letter = queueItem.descriptor.character,
                    nextInterval = queueItem.srsCard.interval,
                    totalReviews = totalReviews,
                    strokeCount = data.strokes.size,
                    mistakes = queueItem.totalMistakes,
                )
            }

            is LetterPracticeItemData.ReadingData -> {
                LetterPracticeSummaryItem.Reading(
                    letter = queueItem.descriptor.character,
                    totalReviews = totalReviews,
                    nextInterval = queueItem.srsCard.interval
                )
            }

            else -> error("Unsupported")
        }
    }

    override fun getLoadingState(): LetterPracticeQueueState {
        return LetterPracticeQueueState.Loading
    }

    override suspend fun getReviewState(
        item: LetterPracticeQueueItem,
        answers: PracticeAnswers
    ): LetterPracticeQueueState {
        return LetterPracticeQueueState.Review(
            descriptor = item.descriptor,
            data = item.data.await(),
            currentItemRepeat = item.repeats,
            progress = getProgress(),
            answers = answers
        )
    }

    override fun getSummaryState(): LetterPracticeQueueState {
        val instant = timeUtils.now()
        return LetterPracticeQueueState.Summary(
            duration = instant - practiceStartInstant,
            items = summaryItems.values.toList()
        )
    }

}