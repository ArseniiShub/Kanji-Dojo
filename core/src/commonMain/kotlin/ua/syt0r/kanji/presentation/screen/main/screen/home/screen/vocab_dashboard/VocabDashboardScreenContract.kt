package ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard

import androidx.compose.runtime.MutableState
import kotlinx.coroutines.flow.StateFlow
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DeckDashboardListState
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DecksMergeRequestData
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.DecksSortRequestData
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.dashboard_common.VocabDeckDashboardPracticeTypeItem
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.VocabDeckSearchGroupData
import ua.syt0r.kanji.presentation.screen.main.screen.home.screen.vocab_dashboard.use_case.VocabDeckSearchWordData
import ua.syt0r.kanji.presentation.screen.main.screen.vocab_card.VocabCardEditResult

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
