package io.github.arseniishub.kanjidojo.core.sync.drive

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.security.MessageDigest

actual fun sha256Digest(bytes: ByteArray): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(bytes)

class AndroidExternalUrlOpener(
    private val context: Context
) : ExternalUrlOpener {

    override fun open(url: String) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

}