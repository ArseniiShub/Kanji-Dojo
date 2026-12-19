package io.github.arseniishub.kanjidojo.presentation.screen

import android.content.Context
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.util.withJson
import io.github.arseniishub.kanjidojo.R
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.credits.GetCreditLibrariesUseCase

class AndroidGetCreditLibrariesUseCase(
    private val context: Context
) : GetCreditLibrariesUseCase {

    override suspend fun invoke(): Libs {
        return Libs.Builder().withJson(context, R.raw.aboutlibraries).build()
    }

}