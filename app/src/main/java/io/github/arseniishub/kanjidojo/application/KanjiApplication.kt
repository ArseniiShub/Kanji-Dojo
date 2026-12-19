package io.github.arseniishub.kanjidojo.application

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import io.github.arseniishub.kanjidojo.di.appComponentsModule
import io.github.arseniishub.kanjidojo.di.appModules

class KanjiApplication : Application() {

    companion object {
        private val modules = appModules + appComponentsModule
    }

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@KanjiApplication)
            loadKoinModules(modules)
        }
    }

}