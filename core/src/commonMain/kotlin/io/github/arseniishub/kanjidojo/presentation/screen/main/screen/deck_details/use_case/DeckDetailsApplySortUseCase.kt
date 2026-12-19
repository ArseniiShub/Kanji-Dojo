package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case

import io.github.arseniishub.kanjidojo.presentation.common.ScreenLetterPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.DeckDetailsItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.LettersSortOption

interface DeckDetailsApplySortUseCase {
    operator fun invoke(
        items: List<DeckDetailsItemData.LetterData>,
        practiceType: ScreenLetterPracticeType,
        sortOption: LettersSortOption,
        isDescending: Boolean,
    ): List<DeckDetailsItemData.LetterData>
}

class DefaultDeckDetailsApplySortUseCase : DeckDetailsApplySortUseCase {

    override fun invoke(
        items: List<DeckDetailsItemData.LetterData>,
        practiceType: ScreenLetterPracticeType,
        sortOption: LettersSortOption,
        isDescending: Boolean,
    ): List<DeckDetailsItemData.LetterData> {
        val comparator = when (sortOption) {
            LettersSortOption.ADD_ORDER -> {

                val reviewDateComparator: Comparator<DeckDetailsItemData.LetterData> = when (
                    isDescending
                ) {
                    true -> compareByDescending { it.positionInPractice }
                    false -> compareBy { it.positionInPractice }
                }

                reviewDateComparator

            }

            LettersSortOption.NAME -> {

                val nameComparator: Comparator<DeckDetailsItemData.LetterData> =
                    when (isDescending) {
                        true -> compareByDescending { it.character }
                        false -> compareBy { it.character }
                    }

                nameComparator

            }

            LettersSortOption.FREQUENCY -> {

                val frequencyComparator: Comparator<DeckDetailsItemData.LetterData> =
                    when (isDescending) {
                        true -> compareByDescending { it.frequency }
                        false -> compareBy { it.frequency }
                    }

                frequencyComparator.thenBy { it.character }

            }

            LettersSortOption.REVIEW_TIME -> {
                when {
                    isDescending -> compareByDescending {
                        it.summaryMap.getValue(practiceType).expectedReviewDate
                    }

                    else -> compareBy {
                        it.summaryMap.getValue(practiceType).expectedReviewDate
                    }
                }
            }
        }

        return items.sortedWith(comparator)
    }

}
