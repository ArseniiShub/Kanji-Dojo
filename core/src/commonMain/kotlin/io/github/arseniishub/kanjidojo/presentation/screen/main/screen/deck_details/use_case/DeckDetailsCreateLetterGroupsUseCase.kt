package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case

import io.github.arseniishub.kanjidojo.core.japanese.hiraganaToKatakana
import io.github.arseniishub.kanjidojo.core.srs.SrsItemStatus
import io.github.arseniishub.kanjidojo.presentation.common.ScreenLetterPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.DeckDetailsItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.DeckDetailsListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.DeckDetailsListItemKey
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.PracticeGroupSummary

interface DeckDetailsCreateLetterGroupsUseCase {

    operator fun invoke(
        items: List<DeckDetailsItemData.LetterData>,
        visibleItems: List<DeckDetailsItemData.LetterData>,
        type: ScreenLetterPracticeType,
        probeKanaGroups: Boolean,
        previousSelectionStates: Map<DeckDetailsListItemKey, Boolean>?,
    ): LetterGroupsCreationResult

}

data class LetterGroupsCreationResult(
    val kanaGroups: Boolean,
    val groups: List<DeckDetailsListItem.Group>
)

class DefaultDeckDetailsCreateLetterGroupsUseCase :
    DeckDetailsCreateLetterGroupsUseCase {

    companion object {
        private const val CharactersInGroup = 6

        private val HiraganaBaseGroups = listOf(
            "あいうえお",
            "かきくけこ",
            "さしすせそ",
            "たちつてと",
            "なにぬねの",
            "はひふへほ",
            "まみむめも",
            "らりるれろ",
            "やゆよ",
            "わをん"
        )

        private val HiraganaFullGroups = HiraganaBaseGroups + listOf(
            "がぎぐげご",
            "ざじずぜぞ",
            "だぢづでど",
            "ばびぶべぼ",
            "ぱぴぷぺぽ"
        )

        private val KatakanaBaseGroups = HiraganaBaseGroups.groupsToKatakana()
        private val KatakanaFullGroups = HiraganaFullGroups.groupsToKatakana()

        private fun List<String>.groupsToKatakana(): List<String> = map { groupString ->
            groupString.toCharArray().joinToString("") { hiraganaToKatakana(it).toString() }
        }

    }


    override fun invoke(
        items: List<DeckDetailsItemData.LetterData>,
        visibleItems: List<DeckDetailsItemData.LetterData>,
        type: ScreenLetterPracticeType,
        probeKanaGroups: Boolean,
        previousSelectionStates: Map<DeckDetailsListItemKey, Boolean>?,
    ): LetterGroupsCreationResult {

        val itemsMap = items.associateBy { it.character }
        val characters = itemsMap.keys

        val (chunkedGroups: List<List<DeckDetailsItemData.LetterData>>, kanaGroupsFound: Boolean) = when {
            !probeKanaGroups -> visibleItems.chunked(CharactersInGroup) to false

            HiraganaBaseGroups.areMatchingSets(characters) -> {
                HiraganaBaseGroups.associateGroupsWithItems(itemsMap) to true
            }

            HiraganaFullGroups.areMatchingSets(characters) -> {
                HiraganaFullGroups.associateGroupsWithItems(itemsMap) to true
            }

            KatakanaBaseGroups.areMatchingSets(characters) -> {
                KatakanaBaseGroups.associateGroupsWithItems(itemsMap) to true
            }

            KatakanaFullGroups.areMatchingSets(characters) -> {
                KatakanaFullGroups.associateGroupsWithItems(itemsMap) to true
            }

            else -> visibleItems.chunked(CharactersInGroup) to false
        }

        val groups = chunkedGroups.mapIndexed { index, groupItems ->
            createGroup(
                index = index,
                groupItems = groupItems,
                practiceType = type,
                previousSelectionStates = previousSelectionStates,
            )
        }

        return LetterGroupsCreationResult(
            kanaGroups = kanaGroupsFound,
            groups = groups
        )
    }

    private fun List<String>.areMatchingSets(characters: Set<String>): Boolean {
        val set = flatMap { it.map { it.toString() } }.toSet()
        return set.size == characters.size && characters.intersect(set).size == set.size
    }

    private fun List<String>.associateGroupsWithItems(
        itemsMap: Map<String, DeckDetailsItemData.LetterData>,
    ): List<List<DeckDetailsItemData.LetterData>> = map { groupString ->
        groupString.map { char -> itemsMap.getValue(char.toString()) }
    }

    private fun createGroup(
        index: Int,
        groupItems: List<DeckDetailsItemData.LetterData>,
        practiceType: ScreenLetterPracticeType,
        previousSelectionStates: Map<DeckDetailsListItemKey, Boolean>?,
    ): DeckDetailsListItem.Group {

        val itemReviewStates = groupItems.map { it.summaryMap.getValue(practiceType).srsItemStatus }

        val groupReviewState = when {
            itemReviewStates.all { it == SrsItemStatus.Done } -> SrsItemStatus.Done
            itemReviewStates.any { it == SrsItemStatus.Review } -> SrsItemStatus.Review
            else -> SrsItemStatus.New
        }

        val summary = when (practiceType) {
            ScreenLetterPracticeType.Writing -> PracticeGroupSummary(
                firstReviewDate = groupItems
                    .mapNotNull {
                        it.summaryMap.getValue(ScreenLetterPracticeType.Writing).firstReviewDate
                    }
                    .minOrNull(),
                lastReviewDate = groupItems
                    .mapNotNull {
                        it.summaryMap.getValue(ScreenLetterPracticeType.Writing).lastReviewDate
                    }
                    .maxOrNull(),
                state = groupReviewState
            )

            ScreenLetterPracticeType.Reading -> PracticeGroupSummary(
                firstReviewDate = groupItems
                    .mapNotNull {
                        it.summaryMap.getValue(ScreenLetterPracticeType.Reading).firstReviewDate
                    }
                    .minOrNull(),
                lastReviewDate = groupItems
                    .mapNotNull {
                        it.summaryMap.getValue(ScreenLetterPracticeType.Reading).lastReviewDate
                    }
                    .maxOrNull(),
                state = groupReviewState
            )
        }

        val key = DeckDetailsListItemKey(
            value = groupItems.joinToString("") { it.character }
        )

        return DeckDetailsListItem.Group(
            index = index + 1,
            key = key,
            items = groupItems,
            summary = summary,
            reviewState = groupReviewState,
            initialSelectionState = previousSelectionStates?.get(key) ?: false
        )
    }

}
