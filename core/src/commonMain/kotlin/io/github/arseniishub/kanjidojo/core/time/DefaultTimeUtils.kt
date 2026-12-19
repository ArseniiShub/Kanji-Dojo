package io.github.arseniishub.kanjidojo.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

object DefaultTimeUtils : TimeUtils {

    override fun getCurrentDate(): LocalDate = getCurrentTime().date

    override fun getCurrentTime(): LocalDateTime =
        Clock.System.now().toLocalDateTime(TimeZoneContext.System.currentTimeZone())

    override fun now(): Instant = Clock.System.now()
}
