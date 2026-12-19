package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard

import androidx.compose.runtime.MutableState
import kotlinx.coroutines.flow.StateFlow
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksMergeRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksSortRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.VocabDeckDashboardPracticeTypeItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.VocabDeckSearchGroupData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.VocabDeckSearchWordData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardEditResult

interface VocabDashboardScreenContract {

    interface ViewModel {

        val screenState: StateFlow<ScreenState>
        val searchState: StateFlow<VocabDashboardSearchState>

        fun mergeDecks(data: DecksMergeRequestData)
        fun sortDecks(data: DecksSortRequestData)
        fun onSearchQueryChange(query: String)
        fun removeSearchWord(deckId: Long, word: VocabDeckSearchWordData)
        fun onVocabCardEditResult(result: VocabCardEditResult.CardEdit)

    }

    sealed interface ScreenState {

        object Loading : ScreenState

        data class Loaded(
            val listState: DeckDashboardListState,
            val practiceTypeItems: List<VocabDeckDashboardPracticeTypeItem>,
            val selectedPracticeTypeItem: MutableState<VocabDeckDashboardPracticeTypeItem>,
        ) : ScreenState

    }

    /**
     * [groups] are the results for [query]; when [isLoading] is true a search
     * for a newer query is in flight and [groups] may be stale.
     */
    data class VocabDashboardSearchState(
        val query: String,
        val groups: List<VocabDeckSearchGroupData>,
        val isLoading: Boolean
    )

}
