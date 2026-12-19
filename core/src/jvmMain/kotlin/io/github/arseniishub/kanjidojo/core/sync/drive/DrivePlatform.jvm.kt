package io.github.arseniishub.kanjidojo.core.sync.drive

import java.awt.Desktop
import java.net.URI
import java.security.MessageDigest

actual fun sha256Digest(bytes: ByteArray): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(bytes)

class JvmExternalUrlOpener : ExternalUrlOpener {

    override fun open(url: String) {
        Desktop.getDesktop().browse(URI(url))
    }

}