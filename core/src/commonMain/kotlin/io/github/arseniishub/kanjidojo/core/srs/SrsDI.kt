package io.github.arseniishub.kanjidojo.core.srs

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.koin.core.module.Module
import io.github.arseniishub.kanjidojo.core.srs.fsrs.DefaultFsrsScheduler
import io.github.arseniishub.kanjidojo.core.srs.fsrs.Fsrs5
import io.github.arseniishub.kanjidojo.core.srs.fsrs.FsrsScheduler
import io.github.arseniishub.kanjidojo.core.srs.use_case.DefaultGetSrsStatusUseCase
import io.github.arseniishub.kanjidojo.core.srs.use_case.DefaultMakeSrsCardDueUseCase
import io.github.arseniishub.kanjidojo.core.srs.use_case.GetSrsStatusUseCase
import io.github.arseniishub.kanjidojo.core.srs.use_case.MakeSrsCardDueUseCase

fun Module.applySrsDefinitions() {

    single<DailyLimitManager> {
        DefaultDailyLimitManager(
            appPreferences = get()
        )
    }

    single<LetterSrsManager> {
        DefaultLetterSrsManager(
            dailyLimitManager = get(),
            practiceRepository = get(),
            srsCardRepository = get(),
            reviewHistoryRepository = get(),
            timeUtils = get(),
            appPreferences = get(),
            coroutineScope = CoroutineScope(Dispatchers.IO)
        )
    }

    factory<GetSrsStatusUseCase> {
        DefaultGetSrsStatusUseCase(timeUtils = get())
    }

    factory<MakeSrsCardDueUseCase> {
        DefaultMakeSrsCardDueUseCase(
            srsCardRepository = get(),
            fsrsScheduler = get(),
            timeUtils = get()
        )
    }

    single<SrsCardRepository> {
        DefaultSrsCardRepository(fsrsCardRepository = get())
    }

    factory<SrsScheduler> { DefaultSrsScheduler(fsrsScheduler = get()) }
    factory<FsrsScheduler> { DefaultFsrsScheduler(Fsrs5()) }

    single<VocabSrsManager> {
        DefaultVocabSrsManager(
            practiceRepository = get(),
            srsCardRepository = get(),
            dailyLimitManager = get(),
            timeUtils = get(),
            appPreferences = get(),
            reviewHistoryRepository = get(),
            coroutineScope = CoroutineScope(Dispatchers.IO)
        )
    }

}