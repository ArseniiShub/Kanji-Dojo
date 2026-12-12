package ua.syt0r.kanji

import org.koin.dsl.module
import ua.syt0r.kanji.presentation.multiplatformViewModel
import ua.syt0r.kanji.presentation.screen.main.FdroidAccountScreenContent
import ua.syt0r.kanji.presentation.screen.main.FdroidAccountScreenContract
import ua.syt0r.kanji.presentation.screen.main.FdroidAccountScreenViewModel
import ua.syt0r.kanji.presentation.screen.main.screen.account.AccountScreenContract

val flavorModule = module {

    single<AccountScreenContract.Content> { FdroidAccountScreenContent }

    multiplatformViewModel<FdroidAccountScreenContract.ViewModel> {
        FdroidAccountScreenViewModel(
            coroutineScope = it.component1(),
            accountManager = get()
        )
    }

}