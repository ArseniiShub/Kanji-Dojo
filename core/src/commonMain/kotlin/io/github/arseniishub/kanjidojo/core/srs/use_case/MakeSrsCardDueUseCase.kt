package io.github.arseniishub.kanjidojo.core.srs.use_case

import io.github.arseniishub.kanjidojo.core.srs.SrsCard
import io.github.arseniishub.kanjidojo.core.srs.SrsCardKey
import io.github.arseniishub.kanjidojo.core.srs.SrsCardRepository
import io.github.arseniishub.kanjidojo.core.srs.fsrs.FsrsCardParams
import io.github.arseniishub.kanjidojo.core.srs.fsrs.FsrsScheduler
import io.github.arseniishub.kanjidojo.core.time.TimeUtils
import kotlin.time.Duration

/**
 * Makes the card due in the next daily session by rewriting its schedule to
 * last_review = now, interval = 0. The learned difficulty/stability are left
 * untouched: FSRS treats the next real review as a normal one and derives a
 * healthy interval from the stored params.
 *
 * Cards that were never reviewed have no stored row; their state is seeded with
 * the algorithm's initial values, as if the first review just happened with a
 * "Good" answer (the neutral rating), so the next real review behaves exactly
 * like the one of a freshly learned card.
 */
interface MakeSrsCardDueUseCase {
    suspend operator fun invoke(key: SrsCardKey)
}

class DefaultMakeSrsCardDueUseCase(
    private val srsCardRepository: SrsCardRepository,
    private val fsrsScheduler: FsrsScheduler,
    private val timeUtils: TimeUtils
) : MakeSrsCardDueUseCase {

    override suspend fun invoke(key: SrsCardKey) {
        val reviewTime = timeUtils.now()

        val card = srsCardRepository.get(key)?.fsrsCard?.let { fsrsCard ->
            // Stored rows always have existing params (New cards are not stored at all)
            val params = fsrsCard.params as FsrsCardParams.Existing
            fsrsCard.copy(
                params = params.copy(reviewTime = reviewTime),
                interval = Duration.ZERO
            )
        } ?: fsrsScheduler.schedule(fsrsScheduler.newCard(), reviewTime).good
            .copy(interval = Duration.ZERO)

        srsCardRepository.update(key, SrsCard(card))
    }

}
