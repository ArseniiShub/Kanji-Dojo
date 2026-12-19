package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info

import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.arseniishub.kanjidojo.core.japanese.isKanji
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenContract.ScreenState

class InfoScreenViewModel(
    private val viewModelScope: CoroutineScope,
    private val screenData: InfoScreenData,
    private val loadLetterStateUseCase: InfoScreenContract.LoadLetterStateUseCase,
    private val loadVocabStateUseCase: InfoScreenContract.LoadVocabStateUseCase,
    private val makeDeckEntryDueUseCase: InfoScreenContract.MakeDeckEntryDueUseCase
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

    private suspend fun InfoScreenData.toState(): ScreenState {
        return when (this) {
            is InfoScreenData.Letter -> {
                if (letter.length == 1) {
                    loadLetterStateUseCase(letter, viewModelScope)
                } else {
                    loadVocabStateUseCase(asVocabData(), viewModelScope)
                }
            }

            is InfoScreenData.Vocab -> {
                loadVocabStateUseCase(this, viewModelScope)
            }
        }
    }

    private fun InfoScreenData.Letter.asVocabData(): InfoScreenData.Vocab {
        val kanjiReading: String?
        val kanaReading: String?

        when {
            letter.any { it.isKanji() } -> {
                kanjiReading = letter
                kanaReading = null
            }

            else -> {
                kanjiReading = null
                kanaReading = letter
            }
        }

        return InfoScreenData.Vocab(
            id = null,
            kanjiReading = kanjiReading,
            kanaReading = kanaReading
        )
    }

}
