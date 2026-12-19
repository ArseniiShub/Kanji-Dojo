package io.github.arseniishub.kanjidojo.core.sync.drive

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import org.koin.core.context.GlobalContext

class DriveOAuthRedirectActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val data = intent.data
        val client = GlobalContext.get().get<DriveOAuthClient>()

        client.handleRedirect(
            code = data?.getQueryParameter("code"),
            state = data?.getQueryParameter("state"),
            error = data?.getQueryParameter("error"),
        ) {
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                bringAppToForeground()
                finish()
            }
        }
    }

    private fun bringAppToForeground() {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(launchIntent)
        }
    }
}
