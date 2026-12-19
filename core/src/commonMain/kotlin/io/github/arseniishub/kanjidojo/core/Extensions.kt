package io.github.arseniishub.kanjidojo.core

import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.math.PI
import kotlin.time.Instant

fun toRadians(deg: Double): Double = deg / 180.0 * PI

/***
 * iOS has issues with variable arguments, waiting for better kotlin native supports
 */
expect fun String.format(vararg args: String): String

expect fun Float.formatted(precisionDigits: Int): String

expect fun Char.getUnicodeHex(): String

fun <T> T.runUnit(scope: T.() -> Unit) {
    scope()
}

fun Instant.toLocalDateTime() = toLocalDateTime(TimeZoneContext.System.currentTimeZone())
