package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import io.github.arseniishub.kanjidojo.core.appData.VocabSimilarGroup
import io.github.arseniishub.kanjidojo.core.appData.VocabSimilarMember
import io.github.arseniishub.kanjidojo.core.appData.VocabSimilarWords
import io.github.arseniishub.kanjidojo.core.appData.data.JapaneseWord
import io.github.arseniishub.kanjidojo.core.appData.data.VocabReading
import io.github.arseniishub.kanjidojo.presentation.common.AppListItem
import io.github.arseniishub.kanjidojo.presentation.common.FuriganaWordHeadline
import io.github.arseniishub.kanjidojo.presentation.common.theme.Dimens
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.InfoScreenNumberedFuriganaRow
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.infoScreenExpandableSection

internal fun LazyListScope.expandableSimilarMeaningsSection(
    similarWords: VocabSimilarWords,
    wordReading: VocabReading,
    expanded: MutableState<Boolean>,
    onWordClick: (JapaneseWord) -> Unit,
    onFuriganaClick: (String) -> Unit,
) {
    if (similarWords.groups.isEmpty()) return

    infoScreenExpandableSection(
        headerText = "Similar meanings",
        headerCount = similarWords.groups.sumOf { it.members.size },
        expanded = expanded,
        expandedContent = {
            // Member rows keep a continuous index across all groups.
            var memberIndex = 0
            similarWords.groups.forEach { group ->
                item { SimilarMeaningGroupHeader(group, wordReading, onFuriganaClick) }
                val members = group.members
                for (i in members.indices) {
                    val index = memberIndex
                    memberIndex++
                    item {
                        SimilarWordMemberListItem(
                            index = index,
                            member = members[i],
                            onWordClick = onWordClick,
                            onFuriganaClick = onFuriganaClick,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun SimilarMeaningGroupHeader(
    group: VocabSimilarGroup,
    wordReading: VocabReading,
    onFuriganaClick: (String) -> Unit,
) {
    // Card separates the group anchor (viewed word + sense + description) from member rows.
    Column(
        modifier = Modifier
            .padding(
                horizontal = Dimens.ContentPaddingSmall,
                vertical = Dimens.SpacingMid,
            )
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
            )
            .padding(Dimens.SpacingBig),
    ) {
        SelectionContainer {
            FuriganaWordHeadline(
                reading = wordReading,
                glossary = group.senseGloss.orEmpty(),
                onFuriganaClick = onFuriganaClick,
            )
        }
        group.description?.let { description ->
            SelectionContainer {
                Text(
                    text = description,
                    modifier = Modifier.padding(top = Dimens.SpacingMid),
                )
            }
        }
        group.examples?.let { examples ->
            SelectionContainer {
                SimilarExampleText(examples)
            }
        }
    }
}

@Composable
private fun SimilarWordMemberListItem(
    index: Int,
    member: VocabSimilarMember,
    onWordClick: (JapaneseWord) -> Unit,
    onFuriganaClick: (String) -> Unit,
) {
    val word = member.word
    // Curated sense gloss, falling back to the first gloss; ellipsized to one line.
    val gloss = member.senseGloss
        ?: word.glossary.firstOrNull()
            .orEmpty()
    AppListItem(
        headlineContent = {
            InfoScreenNumberedFuriganaRow(
                index = index,
                supporting = member.description?.let { description ->
                    { SimilarWordMemberNoteText(description, member.examples) }
                },
            ) {
                SelectionContainer {
                    FuriganaWordHeadline(
                        reading = word.reading,
                        glossary = gloss,
                        onFuriganaClick = onFuriganaClick,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        onClick = { onWordClick(word) },
    )
}

@Composable
private fun SimilarWordMemberNoteText(description: String, examples: String?) {
    SelectionContainer {
        // Top padding keeps the note off the single-line headline.
        Column(modifier = Modifier.padding(top = Dimens.SpacingMid)) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SimilarExampleText(examples)
        }
    }
}

@Composable
private fun SimilarExampleText(examples: String?) {
    examples?.takeIf { it.isNotBlank() }?.let { examples ->
        Text(
            text = examples,
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Dimens.SpacingSmall),
        )
    }
}
