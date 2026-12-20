package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.useCase

import androidx.compose.runtime.snapshotFlow
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.core.RefreshableData
import io.github.arseniishub.kanjidojo.core.VocabCardResolver
import io.github.arseniishub.kanjidojo.core.appData.AppDataRepository
import io.github.arseniishub.kanjidojo.core.userData.database.VocabCardData
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditItemAction
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.DeckEditScreenConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckEdit.VocabDeckEditListItem
import io.github.arseniishub.kanjidojo.vocab_card_missing_meaning
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString

interface LoadDeckEditVocabDataUseCase {

    suspend operator fun invoke(
        configuration: DeckEditScreenConfiguration.VocabDeck,
        defaultListItemAction: DeckEditItemAction,
        viewModelScope: CoroutineScope,
    ): DeckEditVocabData

    fun handleMeaningLoading(item: VocabDeckEditListItem, scope: CoroutineScope)
}

data class DeckEditVocabData(val title: String?, val items: List<VocabDeckEditListItem>)

class DefaultLoadDeckEditVocabDataUseCase(
    private val practiceRepository: VocabPracticeRepository,
    private val appDataRepository: AppDataRepository,
    private val vocabCardResolver: VocabCardResolver,
) : LoadDeckEditVocabDataUseCase {

    override suspend operator fun invoke(
        configuration: DeckEditScreenConfiguration.VocabDeck,
        defaultListItemAction: DeckEditItemAction,
        viewModelScope: CoroutineScope,
    ): DeckEditVocabData = withContext(Dispatchers.IO) {
        when (configuration) {
            is DeckEditScreenConfiguration.VocabDeck.CreateNew -> {
                DeckEditVocabData(null, emptyList())
            }

            is DeckEditScreenConfiguration.VocabDeck.CreateDerived -> {
                val classificationValue = configuration.classification.dbValue
                val words = appDataRepository.getImportDeckWords(classificationValue)

                DeckEditVocabData(
                    title = configuration.title,
                    items = words.mapIndexed { index, card ->
                        val cardData = VocabCardData(
                            kanjiReading = card.kanji,
                            kanaReading = card.kana,
                            meaning = card.meaning,
                            dictionaryWordId = card.id,
                        )
                        VocabDeckEditListItem(
                            index = index,
                            cardData = cardData,
                            savedVocabCard = null,
                            initialAction = defaultListItemAction,
                        ).apply { handleMeaningLoading(this, viewModelScope) }
                    },
                )
            }

            is DeckEditScreenConfiguration.VocabDeck.Edit -> {
                val deckCardIdList = practiceRepository.getCardIdList(configuration.vocabDeckId)
                val deckEditCards = deckCardIdList
                    // Skip cards that are missing from the (potentially stale) cache —
                    // getCard falls back to a fresh database read.
                    .mapNotNull { cardId -> vocabCardResolver.getCard(cardId) }
                    .mapIndexed { i, card ->
                        VocabDeckEditListItem(
                            index = i,
                            cardData = card.data,
                            savedVocabCard = card,
                            initialAction = defaultListItemAction,
                        ).apply { handleMeaningLoading(this, viewModelScope) }
                    }

                DeckEditVocabData(
                    title = configuration.title,
                    items = deckEditCards,
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun handleMeaningLoading(item: VocabDeckEditListItem, scope: CoroutineScope) {
        item.meaning.subscriptionCount
            .map { it > 0 }
            .distinctUntilChanged()
            .flatMapLatest { hasSubs ->
                if (hasSubs) {
                    snapshotFlow { item.resultCardData.value }
                } else {
                    flow { }
                }
            }
            .map {
                it.meaning ?: it.dictionaryWordId
                    ?.let { appDataRepository.getDetailedWord(it) }
                    ?.let { it.senseList.firstOrNull()?.glossary?.firstOrNull() }
                    ?: getString(Res.string.vocab_card_missing_meaning)
            }
            .flowOn(Dispatchers.IO)
            .onEach { item.meaning.value = RefreshableData.Loaded(it) }
            .launchIn(scope)
    }
}
