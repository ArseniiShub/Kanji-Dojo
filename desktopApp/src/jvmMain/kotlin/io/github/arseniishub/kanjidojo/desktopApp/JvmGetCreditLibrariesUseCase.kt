package io.github.arseniishub.kanjidojo.desktopApp

import com.mikepenz.aboutlibraries.Libs
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.credits.GetCreditLibrariesUseCase
import org.jetbrains.compose.resources.ExperimentalResourceApi

object JvmGetCreditLibrariesUseCase : GetCreditLibrariesUseCase {

    @OptIn(ExperimentalResourceApi::class)
    override suspend fun invoke(): Libs {
        val json = Res.readBytes("files/aboutlibraries.json").toString(Charsets.UTF_8)
        return Libs.Builder().withJson(json).build()
    }
}
