package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocab_dashboard

import io.github.arseniishub.kanjidojo.core.app_data.data.JapaneseWord

sealed interface VocabPracticePreviewState {
    object Loading : VocabPracticePreviewState
    data class Loaded(val words: List<JapaneseWord>) : VocabPracticePreviewState
}
