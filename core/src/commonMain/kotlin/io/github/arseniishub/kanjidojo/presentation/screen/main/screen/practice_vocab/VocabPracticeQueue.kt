package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import io.github.arseniishub.kanjidojo.core.srs.SrsCardRepository
import io.github.arseniishub.kanjidojo.core.srs.SrsScheduler
import io.github.arseniishub.kanjidojo.core.time.TimeUtils
import io.github.arseniishub.kanjidojo.core.user_data.database.ReviewHistoryRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_common.BasePracticeQueue
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_common.PracticeAnswers
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_common.PracticeQueue
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.MutableVocabReviewState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeQueueItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeQueueItemDescriptor
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabPracticeQueueState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.data.VocabSummaryItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeFlashcardDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeReadingDataUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeSummaryItemUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practice_vocab.use_case.GetVocabPracticeWritingDataUseCase

interface VocabPracticeQueue : PracticeQueue<VocabPracticeQueueState, VocabPracticeQueueItemDescriptor> {

    /**
     * Re-resolves the current queue item's data (e.g. after the card was edited)
     * and emits a fresh review state for it, preserving the flashcard's revealed
     * answer. The item's data deferred is replaced so a later repeat of the same
     * card does not show the pre-edit data.
     */
    suspend fun refreshCurrentReviewState()

}

private typealias BaseVocabPracticeQueue =
        BasePracticeQueue<VocabPracticeQueueState, VocabPracticeQueueItemDescriptor, VocabPracticeQueueItem, VocabSummaryItem>

class DefaultVocabPracticeQueue(
    private val coroutineScope: CoroutineScope,
    timeUtils: TimeUtils,
    srsCardRepository: SrsCardRepository,
    srsScheduler: SrsScheduler,
    private val getFlashcardReviewStateUseCase: GetVocabPracticeFlashcardDataUseCase,
    private val getReadingReviewStateUseCase: GetVocabPracticeReadingDataUseCase,
    private val getWritingReviewStateUseCase: GetVocabPracticeWritingDataUseCase,
    private val getSummaryItemUseCase: GetVocabPracticeSummaryItemUseCase,
    reviewHistoryRepository: ReviewHistoryRepository
) : BaseVocabPracticeQueue(
    practiceScope = coroutineScope,
    timeUtils = timeUtils,
    srsCardRepository = srsCardRepository,
    reviewHistoryRepository = reviewHistoryRepository,
    srsScheduler = srsScheduler
), VocabPracticeQueue {

    override suspend fun VocabPracticeQueueItemDescriptor.toQueueItem(): VocabPracticeQueueItem {
        val srsCardKey = practiceType.dataType.toSrsKey(cardId)
        return VocabPracticeQueueItem(
            descriptor = this,
            srsCardKey = srsCardKey,
            srsCard = srsCardRepository.get(srsCardKey) ?: srsScheduler.newCard(),
            deckId = deckId,
            repeats = 0,
            totalMistakes = 0,
            data = coroutineScope.async(Dispatchers.IO, start = CoroutineStart.LAZY) {
                when (this@toQueueItem) {
                    is VocabPracticeQueueItemDescriptor.Flashcard -> {
                        getFlashcardReviewStateUseCase(this@toQueueItem)
                    }

                    is VocabPracticeQueueItemDescriptor.ReadingPicker -> {
                        getReadingReviewStateUseCase(this@toQueueItem)
                    }

                    is VocabPracticeQueueItemDescriptor.Writing -> {
                        getWritingReviewStateUseCase(this@toQueueItem)
                    }
                }
            }
        )
    }

    override fun createSummaryItem(queueItem: VocabPracticeQueueItem, totalReviews: Deferred<Int>): VocabSummaryItem {
        return getSummaryItemUseCase(queueItem, totalReviews)
    }

    override fun getLoadingState(): VocabPracticeQueueState = VocabPracticeQueueState.Loading

    override suspend fun getReviewState(
        item: VocabPracticeQueueItem,
        answers: PracticeAnswers
    ): VocabPracticeQueueState {
        return VocabPracticeQueueState.Review(
            progress = getProgress(),
            state = item.data.await().toReviewState(coroutineScope, item.descriptor),
            answers = answers
        )
    }

    override suspend fun refreshCurrentReviewState() {
        val item = queue.getOrNull(0) ?: return
        val data = loadItemData(item.descriptor)
        queue[0] = item.copy(data = coroutineScope.async { data })

        val previousState = state.value
        if (previousState is VocabPracticeQueueState.Review) {
            val reviewState = data.toReviewState(coroutineScope, item.descriptor)
            if (reviewState is MutableVocabReviewState.Flashcard) {
                (previousState.state as? MutableVocabReviewState.Flashcard)?.showAnswer?.let {
                    reviewState.showAnswer.value = it.value
                }
            }
            setState(
                VocabPracticeQueueState.Review(
                    progress = previousState.progress,
                    state = reviewState,
                    answers = previousState.answers
                )
            )
        }
    }

    private suspend fun loadItemData(
        descriptor: VocabPracticeQueueItemDescriptor
    ): VocabPracticeItemData {
        return when (descriptor) {
            is VocabPracticeQueueItemDescriptor.Flashcard -> getFlashcardReviewStateUseCase(descriptor)
            is VocabPracticeQueueItemDescriptor.ReadingPicker -> getReadingReviewStateUseCase(descriptor)
            is VocabPracticeQueueItemDescriptor.Writing -> getWritingReviewStateUseCase(descriptor)
        }
    }

    override fun getSummaryState(): VocabPracticeQueueState {
        return VocabPracticeQueueState.Summary(
            duration = timeUtils.now() - practiceStartInstant,
            items = summaryItems.values.toList()
        )
    }

}