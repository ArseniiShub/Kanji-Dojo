package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import io.github.arseniishub.kanjidojo.core.RefreshableData
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import io.github.arseniishub.kanjidojo.presentation.LifecycleAwareViewModel
import io.github.arseniishub.kanjidojo.presentation.LifecycleState
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListMode
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DeckDashboardListState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksMergeRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.DecksSortRequestData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.dashboardCommon.VocabDeckDashboardPracticeTypeItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.VocabDashboardScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.VocabDashboardScreenContract.VocabDashboardSearchState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.MergeVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.SearchDeckWordsUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.SubscribeOnDashboardVocabDecksUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.UpdateVocabDecksOrderUseCase
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.vocabDashboard.useCase.VocabDeckSearchWordData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardEditResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(FlowPreview::class)
class VocabDashboardViewModel(
    private val viewModelScope: CoroutineScope,
    subscribeOnDashboardVocabDecksUseCase: SubscribeOnDashboardVocabDecksUseCase,
    private val mergeVocabDecksUseCase: MergeVocabDecksUseCase,
    private val updateDecksOrderUseCase: UpdateVocabDecksOrderUseCase,
    private val searchDeckWordsUseCase: SearchDeckWordsUseCase,
    private val vocabPracticeRepository: VocabPracticeRepository,
    private val preferencesRepository: PreferencesContract.AppPreferences,
) : VocabDashboardScreenContract.ViewModel,
    LifecycleAwareViewModel {

    private val sortRequestsChannel = Channel<DecksSortRequestData>()
    private val searchQueryFlow = MutableStateFlow("")

    private val _screenState = MutableStateFlow<ScreenState>(ScreenState.Loading)
    override val screenState: StateFlow<ScreenState> = _screenState

    private val _searchState = MutableStateFlow(
        VocabDashboardSearchState(
            query = "",
            groups = emptyList(),
            isLoading = false,
        ),
    )
    override val searchState: StateFlow<VocabDashboardSearchState> = _searchState

    override val lifecycleState: MutableStateFlow<LifecycleState> =
        MutableStateFlow(LifecycleState.Hidden)

    init {

        subscribeOnDashboardVocabDecksUseCase(lifecycleState)
            .onEach { data ->
                _screenState.value = when (data) {
                    is RefreshableData.Loading ->
                        ScreenState.Loading

                    is RefreshableData.Loaded -> {
                        val screenData = data.value
                        val sortByTimeEnabled = preferencesRepository.vocabDashboardSortByTime.get()
                        val listState = DeckDashboardListState(
                            items = screenData.decks,
                            sortByReviewTime = sortByTimeEnabled,
                            showDailyNewIndicator = screenData.dailyLimitEnabled,
                            mode = mutableStateOf(DeckDashboardListMode.Browsing),
                        )

                        val practiceTypeItems = ScreenVocabPracticeType.values()
                            .map { practiceType ->
                                val hasPendingReviews = listState.items.any {
                                    it.studyProgress.getValue(practiceType).run {
                                        dailyNew.isNotEmpty() || dailyDue.isNotEmpty()
                                    }
                                }
                                VocabDeckDashboardPracticeTypeItem(
                                    practiceType = practiceType,
                                    hasPendingReviews = hasPendingReviews,
                                )
                            }

                        val practiceType = ScreenVocabPracticeType
                            .from(preferencesRepository.vocabDashboardPracticeType.get())

                        val selectedItemState = mutableStateOf(
                            practiceTypeItems.first { it.practiceType == practiceType },
                        )

                        snapshotFlow { selectedItemState.value }
                            .map { it.practiceType.preferencesType }
                            .onEach { preferencesRepository.vocabDashboardPracticeType.set(it) }
                            .launchIn(viewModelScope)

                        ScreenState.Loaded(
                            listState = listState,
                            practiceTypeItems = practiceTypeItems,
                            selectedPracticeTypeItem = selectedItemState,
                        )
                    }
                }
            }
            .launchIn(viewModelScope)

        sortRequestsChannel.consumeAsFlow()
            // To avoid infinite loading when rapidly clicking on apply sort button
            .debounce(1.seconds)
            .onEach { updateDecksOrderUseCase.update(it) }
            .launchIn(viewModelScope)

        searchQueryFlow
            .debounce(200.milliseconds)
            .onEach { query ->
                if (query.trim().isEmpty()) {
                    _searchState.value = VocabDashboardSearchState(
                        query = query,
                        groups = emptyList(),
                        isLoading = false,
                    )
                } else {
                    val groups = searchDeckWordsUseCase(query)
                    // Ignore stale results if the query changed while searching
                    if (searchQueryFlow.value == query) {
                        _searchState.value = VocabDashboardSearchState(
                            query = query,
                            groups = groups,
                            isLoading = false,
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    override fun mergeDecks(data: DecksMergeRequestData) {
        _screenState.value = ScreenState.Loading
        viewModelScope.launch { mergeVocabDecksUseCase(data) }
    }

    override fun sortDecks(data: DecksSortRequestData) {
        _screenState.value = ScreenState.Loading
        viewModelScope.launch { sortRequestsChannel.send(data) }
    }

    override fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
        // Reflect the query immediately so the field value stays in sync with input.
        // Only the group lookup is debounced (see the searchQueryFlow pipeline above).
        _searchState.value = _searchState.value.copy(
            query = query,
            isLoading = query.trim().isNotEmpty(),
        )
    }

    override fun removeSearchWord(deckId: Long, word: VocabDeckSearchWordData) {
        viewModelScope.launch {
            vocabPracticeRepository.deleteCardFromDeck(
                deckId = deckId,
                kanji = word.kanjiReading,
                kana = word.kanaReading,
                dictionaryWordId = word.dictionaryWordId,
            )
            refreshCurrentSearchResults()
        }
    }

    override fun onVocabCardEditResult(result: VocabCardEditResult.CardEdit) {
        viewModelScope.launch {
            vocabPracticeRepository.updateCard(result.cardId, result.cardData)
            refreshCurrentSearchResults()
        }
    }

    /**
     * Re-runs the current query after the deck data changed behind it, so the
     * displayed results drop a removed word and reflect an edited one.
     */
    private fun refreshCurrentSearchResults() {
        val query = searchQueryFlow.value
        if (query.trim().isEmpty()) return
        viewModelScope.launch {
            val groups = searchDeckWordsUseCase(query)
            // Ignore stale results if the query changed while searching
            if (searchQueryFlow.value == query) {
                _searchState.value = VocabDashboardSearchState(
                    query = query,
                    groups = groups,
                    isLoading = false,
                )
            }
        }
    }
}
