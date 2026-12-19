package io.github.arseniishub.kanjidojo.core.srs

import io.github.arseniishub.kanjidojo.core.srs.fsrs.FsrsReviewRating
import io.github.arseniishub.kanjidojo.core.srs.fsrs.FsrsScheduler
import kotlin.time.Instant

interface SrsScheduler {
    fun newCard(): SrsCard
    fun answers(data: SrsCard, reviewTime: Instant): SrsAnswers
}

class DefaultSrsScheduler(private val fsrsScheduler: FsrsScheduler) : SrsScheduler {

    override fun newCard(): SrsCard = SrsCard(fsrsScheduler.newCard())

    override fun answers(data: SrsCard, reviewTime: Instant): SrsAnswers =
        fsrsScheduler.schedule(data.fsrsCard, reviewTime).let {
            SrsAnswers(
                again = SrsAnswer(FsrsReviewRating.Again.grade, SrsCard(it.again)),
                hard = SrsAnswer(FsrsReviewRating.Hard.grade, SrsCard(it.hard)),
                good = SrsAnswer(FsrsReviewRating.Good.grade, SrsCard(it.good)),
                easy = SrsAnswer(FsrsReviewRating.Easy.grade, SrsCard(it.easy)),
            )
        }
}
