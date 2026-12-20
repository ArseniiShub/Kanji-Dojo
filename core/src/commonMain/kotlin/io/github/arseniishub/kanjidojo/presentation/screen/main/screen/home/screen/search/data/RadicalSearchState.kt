package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.search.data

data class RadicalSearchState(
    val radicalsListItems: List<RadicalSearchListItem>,
    val characterListItems: List<RadicalSearchListItem>,
    val isLoading: Boolean,
)
