package io.github.arseniishub.kanjidojo.core.srs.useCase

import kotlin.time.Instant
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import io.github.arseniishub.kanjidojo.core.srs.SrsItemStatus
import io.github.arseniishub.kanjidojo.core.time.TimeUtils

interface GetSrsStatusUseCase {
    operator fun invoke(expectedReviewTime: Instant?): SrsItemStatus
}

class DefaultGetSrsStatusUseCase(
    private val timeUtils: TimeUtils
) : GetSrsStatusUseCase {

    override fun invoke(expectedReviewTime: Instant?): SrsItemStatus {
        if (expectedReviewTime == null) return SrsItemStatus.New

        val timeZone = TimeZoneContext.System.currentTimeZone()
        val currentDate = timeUtils.now().toLocalDateTime(timeZone).date
        val expectedReviewDate = expectedReviewTime.toLocalDateTime(timeZone).date
        return when {
            expectedReviewDate > currentDate -> SrsItemStatus.Done
            else -> SrsItemStatus.Review
        }
    }

}