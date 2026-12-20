package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info

import androidx.compose.runtime.mutableStateOf
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract.ScreenState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class InfoScreenViewModel(
    private val viewModelScope: CoroutineScope,
    private val screenData: InfoScreenData,
    private val loadLetterStateUseCase: InfoScreenContract.LoadLetterStateUseCase,
    private val loadVocabStateUseCase: InfoScreenContract.LoadVocabStateUseCase,
    private val makeDeckEntryDueUseCase: InfoScreenContract.MakeDeckEntryDueUseCase,
) : InfoScreenContract.ViewModel {

    override val state = mutableStateOf<ScreenState>(ScreenState.Loading)

    init {
        viewModelScope.launch {
            state.value = withContext(Dispatchers.IO) { screenData.toState() }
        }
    }

    override fun makeDeckEntryDue(entryId: Long) {
        viewModelScope.launch {
            makeDeckEntryDueUseCase(entryId)
            state.value = withContext(Dispatchers.IO) { screenData.toState() }
        }
    }

    private suspend fun InfoScreenData.toState(): ScreenState = when (this) {
        is InfoScreenData.Letter -> loadLetterStateUseCase(letter, viewModelScope)
        is InfoScreenData.Vocab -> loadVocabStateUseCase(this, viewModelScope)
    }
}
