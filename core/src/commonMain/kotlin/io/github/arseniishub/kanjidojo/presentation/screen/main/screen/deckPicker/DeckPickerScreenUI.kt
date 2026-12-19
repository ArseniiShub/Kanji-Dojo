package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arseniishub.kanjidojo.core.appData.WordClassification
import io.github.arseniishub.kanjidojo.core.japanese.CharacterClassification
import io.github.arseniishub.kanjidojo.presentation.common.clickable
import io.github.arseniishub.kanjidojo.presentation.common.jsonSaver
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.DeckPickerScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.DeckPickerCategory
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.DeckPickerDeck
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.LetterDeckPickerDeck
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.deckPicker.data.VocabDeckPickerDeck

private val listHeadingButtonTextStyle: TextStyle
    @Composable
    get() = MaterialTheme.typography.titleLarge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckPickerScreenUI(
    state: State<ScreenState>,
    onUpButtonClick: () -> Unit,
    createEmpty: () -> Unit,
    onLetterDeckClick: (classification: CharacterClassification, title: String) -> Unit,
    onVocabDeckClick: (classification: WordClassification, title: String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = resolveString { deckPicker.title }) },
                navigationIcon = {
                    IconButton(onClick = onUpButtonClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) {
        AnimatedContent(
            targetState = state.value,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
        ) { screenState ->

            when (screenState) {
                ScreenState.Loading -> LoadingState()

                is ScreenState.Loaded -> LoadedState(
                    screenState = screenState,
                    createEmpty = createEmpty,
                    onLetterDeckClick = onLetterDeckClick,
                    onVocabDeckClick = onVocabDeckClick,
                )
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .wrapContentSize(),
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun LoadedState(
    screenState: ScreenState.Loaded,
    createEmpty: () -> Unit,
    onLetterDeckClick: (classification: CharacterClassification, title: String) -> Unit,
    onVocabDeckClick: (classification: WordClassification, title: String) -> Unit,
) {
    val categoryWithIndexMap = screenState.categories.mapIndexed { i, c -> i to c }
    var categoryIndexToExpandedMap by rememberSaveable(stateSaver = jsonSaver()) {
        mutableStateOf(mapOf<Int, Boolean>())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize()
            .wrapContentWidth()
            .widthIn(max = 400.dp)
            .padding(horizontal = 10.dp),
    ) {
        item {
            ListItem(
                content = {
                    Text(
                        text = resolveString { deckPicker.customDeckButton },
                        style = listHeadingButtonTextStyle,
                    )
                },
                trailingContent = {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                },
                modifier = Modifier.clip(MaterialTheme.shapes.large).clickable(createEmpty),
            )
        }

        categoryWithIndexMap.forEach { (categoryIndex, category) ->

            val isExpanded = categoryIndexToExpandedMap[categoryIndex] == true

            val toggleCategoryExpanded = {
                categoryIndexToExpandedMap = categoryIndexToExpandedMap.plus(
                    categoryIndex to !isExpanded,
                )
            }

            item(
                key = "$categoryIndex header",
            ) {
                CategoryHeader(
                    category = category,
                    isExpanded = isExpanded,
                    toggleCategoryExpanded = toggleCategoryExpanded,
                    modifier = Modifier.animateItem(),
                )
            }

            if (isExpanded) {
                item(
                    key = "$categoryIndex description",
                ) {
                    val description = resolveString(category.description)
                    ListItem(
                        content = {
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Justify,
                                ),
                            )
                        },
                        modifier = Modifier.animateItem(),
                    )
                }

                itemsIndexed(
                    items = category.items,
                    key = { index, _ -> "$categoryIndex $index" },
                ) { _, deck ->
                    CategoryItem(
                        deck = deck,
                        onLetterDeckClick = onLetterDeckClick,
                        onVocabDeckClick = onVocabDeckClick,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun CategoryHeader(
    category: DeckPickerCategory,
    isExpanded: Boolean,
    toggleCategoryExpanded: () -> Unit,
    modifier: Modifier,
) {
    ListItem(
        content = {
            Text(
                text = resolveString(category.title),
                style = listHeadingButtonTextStyle,
            )
        },
        trailingContent = {
            val icon = if (isExpanded) {
                Icons.Default.KeyboardArrowUp
            } else {
                Icons.Default.KeyboardArrowDown
            }
            Icon(icon, null)
        },
        modifier = modifier.clip(MaterialTheme.shapes.large).clickable(toggleCategoryExpanded),
    )
}

@Composable
private fun CategoryItem(
    deck: DeckPickerDeck,
    onLetterDeckClick: (classification: CharacterClassification, title: String) -> Unit,
    onVocabDeckClick: (classification: WordClassification, title: String) -> Unit,
    modifier: Modifier,
) {
    val title = resolveString(deck.title)
    ListItem(
        leadingContent = {
            if (deck is LetterDeckPickerDeck) {
                Card(
                    modifier = Modifier.padding(vertical = 8.dp).size(46.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = deck.previewText, fontSize = 30.sp)
                    }
                }
            }
        },
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        trailingContent = {
            if (deck is VocabDeckPickerDeck) {
                Text(
                    text = resolveString { deckPicker.vocabDeckItemWordsCountLabel(deck.wordsCount) },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        modifier = modifier.clip(MaterialTheme.shapes.large).clickable {
            when (deck) {
                is LetterDeckPickerDeck -> onLetterDeckClick(deck.classification, title)
                is VocabDeckPickerDeck -> onVocabDeckClick(deck.classification, title)
            }
        },
    )
}
