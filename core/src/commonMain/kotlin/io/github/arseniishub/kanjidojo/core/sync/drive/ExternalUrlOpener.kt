package io.github.arseniishub.kanjidojo.core.sync.drive

interface ExternalUrlOpener {
    fun open(url: String)
}

expect fun sha256Digest(bytes: ByteArray): ByteArray
