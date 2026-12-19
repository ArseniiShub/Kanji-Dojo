package io.github.arseniishub.kanjidojo.core.time

import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

interface TimeUtils {
    fun getCurrentDate(): LocalDate
    fun getCurrentTime(): LocalDateTime
    fun now(): Instant
}