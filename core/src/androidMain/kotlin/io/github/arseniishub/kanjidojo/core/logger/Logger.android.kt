package io.github.arseniishub.kanjidojo.core.logger

import android.util.Log

private const val LOG_TAG = "KanjiDojo"

actual fun platformLogMessage(message: String) {
    Log.d(
        LOG_TAG,
        buildString {
            append(createBaseMessage())
            append(" ")
            append(message)
        },
    )
}

actual fun platformLogMethod() {
    Log.d(LOG_TAG, createBaseMessage())
}

private fun createBaseMessage() = buildString {
    val threadName = Thread.currentThread().name
    val invokingStackTrace = Thread.currentThread().stackTrace[5]

    append(threadName)
    append(" ")
    append(invokingStackTrace.className.run { substring(lastIndexOf(".") + 1) })
    append(":")
    append(invokingStackTrace.methodName)
}

actual fun platformLogError(message: String) {
    Log.e(
        LOG_TAG,
        buildString {
            append(createBaseMessage())
            append(" ")
            append(message)
        },
    )
}
