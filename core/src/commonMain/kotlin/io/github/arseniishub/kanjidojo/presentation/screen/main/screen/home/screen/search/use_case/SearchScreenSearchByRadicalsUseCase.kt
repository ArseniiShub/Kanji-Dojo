package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.use_case

import io.github.arseniishub.kanjidojo.core.app_data.AppDataRepository
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.SearchScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.data.RadicalSearchListItem
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.data.SearchByRadicalsResult

class SearchScreenSearchByRadicalsUseCase(
    private val appDataRepository: AppDataRepository,
) : SearchScreenContract.SearchByRadicalsUseCase {

    override suspend fun search(radicals: Set<String>): SearchByRadicalsResult {
        if (radicals.isEmpty()) return SearchByRadicalsResult(emptyList(), emptyList())

        val foundCharacters = radicals.toList()
            .let { appDataRepository.getCharactersWithRadicals(it) }

        val dataList = foundCharacters.map { it to appDataRepository.getStrokes(it).size }
            .groupBy { (_, strokesCount) -> strokesCount }
            .map { (strokesCount, listOfPairs) -> strokesCount to listOfPairs.map { it.first } }
            .sortedBy { (strokesCount, _) -> strokesCount }
            .flatMap { (strokesCount, characters) ->
                val listCharacters = characters.sortedBy { it }
                    .map { RadicalSearchListItem.Character(it, true) }
                mutableListOf<RadicalSearchListItem>().apply {
                    add(RadicalSearchListItem.StrokeGroup(strokesCount))
                    addAll(listCharacters)
                }
            }

        return SearchByRadicalsResult(foundCharacters, dataList)
    }

}