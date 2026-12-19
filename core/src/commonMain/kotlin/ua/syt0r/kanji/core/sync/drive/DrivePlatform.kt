package ua.syt0r.kanji.core.sync.drive

interface ExternalUrlOpener {
    fun open(url: String)
}

expect fun sha256Digest(bytes: ByteArray): ByteArray