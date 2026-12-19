package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard

import io.github.arseniishub.kanjidojo.presentation.multiplatformViewModel
import org.koin.dsl.module

val vocabCardScreenModule = module {

    multiplatformViewModel<VocabCardScreenContract.ViewModel> {
        VocabCardViewModel(
            viewModelScope = it.component1(),
            screenMode = it.component2(),
            suggestedVocabCardData = it.component3(),
            appDataRepository = get(),
        )
    }
}
