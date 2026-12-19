package io.github.arseniishub.kanjidojo.core.srs

import io.github.arseniishub.kanjidojo.core.time.TimeUtils
import io.github.arseniishub.kanjidojo.core.userData.database.ReviewHistoryRepository
import io.github.arseniishub.kanjidojo.core.userData.database.VocabPracticeRepository
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

interface VocabSrsManager {
    val dataChangeFlow: SharedFlow<Unit>
    suspend fun getDecks(): VocabSrsDecksData
    suspend fun getDeck(deckId: Long): VocabSrsDeck
    suspend fun getSrsStatus(srsCard: SrsCard?): SrsItemStatus
}

typealias VocabSrsDecksData = SrsDecksData<VocabSrsDeck, VocabPracticeType>
typealias VocabSrsDeckDescriptor = SrsDeckDescriptor<Long, VocabPracticeType>
typealias VocabSrsDeckProgress = SrsDeckProgress<Long>

data class VocabSrsDeck(
    override val id: Long,
    override val title: String,
    override val position: Int,
    override val items: List<Long>,
    override val lastReview: Instant?,
    override val progressMap: Map<VocabPracticeType, VocabSrsDeckProgress>,
) : SrsDeckData<VocabPracticeType, Long>

class DefaultVocabSrsManager(
    private val practiceRepository: VocabPracticeRepository,
    private val srsCardRepository: SrsCardRepository,
    dailyLimitManager: DailyLimitManager,
    timeUtils: TimeUtils,
    private val appPreferences: PreferencesContract.AppPreferences,
    private val reviewHistoryRepository: ReviewHistoryRepository,
    coroutineScope: CoroutineScope,
) : SrsManager<Long, VocabPracticeType, VocabSrsDeck>(
        deckChangesFlow = practiceRepository.changesFlow,
        srsChangesFlow = srsCardRepository.changesFlow,
        dailyLimitManager = dailyLimitManager,
        timeUtils = timeUtils,
        appPreferences = appPreferences,
        coroutineScope = coroutineScope,
    ),
    VocabSrsManager {

    override val practiceTypes: List<VocabPracticeType> = VocabPracticeType.entries

    override suspend fun getDecks(): VocabSrsDecksData = getDecksInternal()

    override suspend fun getDeck(deckId: Long): VocabSrsDeck = getDecksInternal().decks.firstOrNull { it.id == deckId }
        ?: error("Deck with id[$deckId] is not present in the user database")

    override suspend fun getDeckDescriptors(): List<VocabSrsDeckDescriptor> = practiceRepository.getDecks().map {
        val items = practiceRepository.getCardIdList(it.id)
        val historyStats = reviewHistoryRepository
            .getReviewHistoryStatsForKeys(keys = items.map { it.toString() })

        val itemsDataMap = VocabPracticeType.entries.associateWith { practiceType ->
            val itemsData: Map<Long, SrsCardData> = items.associateWith { wordId ->
                val key = practiceType.toSrsKey(wordId)
                val card = srsCardRepository.get(key)
                val itemReviewStats = historyStats[wordId.toString()]
                val practiceTypeStat = itemReviewStats?.practiceTypeToDataMap
                    ?.get(practiceType.srsPracticeType.value)
                SrsCardData(
                    key = key,
                    card = card,
                    status = getSrsStatus(card),
                    lapses = card?.fsrsCard?.lapses ?: 0,
                    repeats = card?.fsrsCard?.repeats ?: 0,
                    firstReview = practiceTypeStat?.firstReview,
                    firstReviewSrsDate = practiceTypeStat?.firstReview?.toSrsDate(),
                    lastReview = card?.lastReview,
                    lastReviewSrsDate = card?.lastReview?.toSrsDate(),
                    expectedReviewDate = card?.expectedReview?.toSrsDate(),
                )
            }
            PracticeTypeDeckData(itemsData = itemsData)
        }

        VocabSrsDeckDescriptor(
            id = it.id,
            title = it.title,
            position = it.position,
            lastReview = historyStats
                .flatMap { it.value.practiceTypeToDataMap.values }
                .maxOfOrNull { it.lastReview },
            items = items,
            itemsData = itemsDataMap,
        )
    }

    override suspend fun getDeckSortConfiguration(): DeckSortConfiguration = DeckSortConfiguration(
        sortByReviewDate = appPreferences.vocabDashboardSortByTime.get(),
    )

    override suspend fun getDeckLimit(
        configuration: DailyLimitConfiguration,
        newDoneToday: Int,
        dueDoneToday: Int,
    ): DeckLimit.EnabledDeckLimit = when {
        configuration.isVocabLimitCombined -> DeckLimit.Combined(
            limit = configuration.vocabCombinedLimit,
            newDone = newDoneToday,
            dueDone = dueDoneToday,
        )

        else -> DeckLimit.Separate(
            limitsMap = configuration.vocabSeparatedLimit,
        )
    }

    override suspend fun createDeck(
        deckDescriptor: VocabSrsDeckDescriptor,
        deckLimit: DeckLimit,
        currentSrsDate: LocalDate,
    ): VocabSrsDeck = VocabSrsDeck(
        id = deckDescriptor.id,
        title = deckDescriptor.title,
        position = deckDescriptor.position,
        lastReview = deckDescriptor.lastReview,
        items = deckDescriptor.items,
        progressMap = deckDescriptor.itemsData.mapValues { (practiceType, deckData) ->
            deckData.toProgress(deckLimit, practiceType, currentSrsDate)
        },
    )
}
