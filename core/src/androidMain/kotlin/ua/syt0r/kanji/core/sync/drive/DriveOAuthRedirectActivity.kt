package ua.syt0r.kanji.core.sync.drive

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import org.koin.core.context.GlobalContext

class DriveOAuthRedirectActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val data = intent.data
        val client = GlobalContext.get().get<DriveOAuthClient>()

        client.handleRedirect(
            code = data?.getQueryParameter("code"),
            state = data?.getQueryParameter("state"),
            error = data?.getQueryParameter("error")
        ) { result ->
            runOnUiThread {
                val message = result.fold(
                    onSuccess = { "Drive connected" },
                    onFailure = { "Drive connect failed: ${it.message}" }
                )
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }

        finish()
    }

}