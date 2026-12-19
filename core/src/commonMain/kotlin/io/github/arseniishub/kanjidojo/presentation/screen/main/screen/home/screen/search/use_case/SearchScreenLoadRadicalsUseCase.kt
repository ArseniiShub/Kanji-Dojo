package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.use_case

import io.github.arseniishub.kanjidojo.core.app_data.AppDataRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.data.RadicalSearchListItem

class SearchScreenLoadRadicalsUseCase(
    private val appDataRepository: AppDataRepository,
) : SearchScreenContract.LoadRadicalsUseCase {

    override suspend fun load(): List<RadicalSearchListItem> {
        return appDataRepository.getRadicals()
            .groupBy { it.strokesCount }
            .toList()
            .sortedBy { it.first }
            .flatMap { (strokes, radicalData) ->
                val listItems = radicalData
                    .map {
                        RadicalSearchListItem.Character(
                            character = it.radical,
                            isEnabled = true
                        )
                    }
                    .sortedBy { it.character }

                mutableListOf<RadicalSearchListItem>().apply {
                    add(RadicalSearchListItem.StrokeGroup(strokes))
                    addAll(listItems)
                }
            }
    }

}