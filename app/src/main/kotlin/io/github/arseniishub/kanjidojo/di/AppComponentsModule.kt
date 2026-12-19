package io.github.arseniishub.kanjidojo.di

import io.github.arseniishub.kanjidojo.presentation.screen.AndroidGetCreditLibrariesUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.credits.GetCreditLibrariesUseCase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appComponentsModule = module {

    factory<GetCreditLibrariesUseCase> {
        AndroidGetCreditLibrariesUseCase(
            context = androidContext(),
        )
    }
}
