package io.github.arseniishub.kanjidojo.core.srs.use_case

import kotlin.time.Instant
import kotlinx.datetime.TimeZone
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

        val timeZone = TimeZone.currentSystemDefault()
        val currentDate = timeUtils.now().toLocalDateTime(timeZone).date
        val expectedReviewDate = expectedReviewTime.toLocalDateTime(timeZone).date
        return when {
            expectedReviewDate > currentDate -> SrsItemStatus.Done
            else -> SrsItemStatus.Review
        }
    }

}