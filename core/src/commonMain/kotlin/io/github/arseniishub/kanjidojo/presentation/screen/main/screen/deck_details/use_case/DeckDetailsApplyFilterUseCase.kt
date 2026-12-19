package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.use_case

import io.github.arseniishub.kanjidojo.core.srs.SrsItemStatus
import io.github.arseniishub.kanjidojo.presentation.common.ScreenLetterPracticeType
import io.github.arseniishub.kanjidojo.presentation.common.ScreenVocabPracticeType
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.DeckDetailsItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deck_details.data.FilterConfiguration

interface DeckDetailsApplyFilterUseCase {

    operator fun invoke(
        items: List<DeckDetailsItemData.LetterData>,
        practiceType: ScreenLetterPracticeType,
        filterConfiguration: FilterConfiguration,
    ): List<DeckDetailsItemData.LetterData>

    operator fun invoke(
        items: List<DeckDetailsItemData.VocabData>,
        practiceType: ScreenVocabPracticeType,
        filterConfiguration: FilterConfiguration,
    ): List<DeckDetailsItemData.VocabData>

}

class DefaultDeckDetailsApplyFilterUseCase : DeckDetailsApplyFilterUseCase {

    override fun invoke(
        items: List<DeckDetailsItemData.LetterData>,
        practiceType: ScreenLetterPracticeType,
        filterConfiguration: FilterConfiguration,
    ): List<DeckDetailsItemData.LetterData> {
        return items.filter {
            val srsStatus = it.summaryMap.getValue(practiceType).srsItemStatus
            when (srsStatus) {
                SrsItemStatus.New -> filterConfiguration.showNew
                SrsItemStatus.Review -> filterConfiguration.showDue
                SrsItemStatus.Done -> filterConfiguration.showDone
            }
        }
    }

    override fun invoke(
        items: List<DeckDetailsItemData.VocabData>,
        practiceType: ScreenVocabPracticeType,
        filterConfiguration: FilterConfiguration
    ): List<DeckDetailsItemData.VocabData> {
        return items.filter {
            val reviewState = it.srsStatus.getValue(practiceType)
            when (reviewState) {
                SrsItemStatus.New -> filterConfiguration.showNew
                SrsItemStatus.Review -> filterConfiguration.showDue
                SrsItemStatus.Done -> filterConfiguration.showDone
            }
        }
    }

}
