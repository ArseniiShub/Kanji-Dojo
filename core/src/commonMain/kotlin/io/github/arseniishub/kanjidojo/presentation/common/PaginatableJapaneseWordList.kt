package io.github.arseniishub.kanjidojo.presentation.common

import io.github.arseniishub.kanjidojo.core.app_data.data.JapaneseWord

data class PaginatableJapaneseWordList(
    val totalCount: Int,
    val items: List<JapaneseWord>
) {
    val canLoadMore: Boolean = totalCount > items.size
}