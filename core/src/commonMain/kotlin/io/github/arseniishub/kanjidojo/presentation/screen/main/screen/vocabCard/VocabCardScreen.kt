package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.core.userData.database.VocabCardData
import io.github.arseniishub.kanjidojo.presentation.common.AppCheckBox
import io.github.arseniishub.kanjidojo.presentation.common.AppDropdownMenu
import io.github.arseniishub.kanjidojo.presentation.common.AppDropdownMenuItem
import io.github.arseniishub.kanjidojo.presentation.common.AppListItem
import io.github.arseniishub.kanjidojo.presentation.common.AppTextField
import io.github.arseniishub.kanjidojo.presentation.common.theme.Dimens
import io.github.arseniishub.kanjidojo.presentation.common.theme.neutralButtonColors
import io.github.arseniishub.kanjidojo.presentation.common.ui.FancyLoading
import io.github.arseniishub.kanjidojo.presentation.dialog.SaveWordDialog
import io.github.arseniishub.kanjidojo.presentation.getMultiplatformViewModel
import io.github.arseniishub.kanjidojo.presentation.screen.main.MainNavigationState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardScreenContract.ScreenState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.vocabCard.VocabCardScreenContract.VocabCardResultStorage
import io.github.arseniishub.kanjidojo.vocab_card_action_add
import io.github.arseniishub.kanjidojo.vocab_card_action_edit
import io.github.arseniishub.kanjidojo.vocab_card_action_save
import io.github.arseniishub.kanjidojo.vocab_card_dictionary_meaning
import io.github.arseniishub.kanjidojo.vocab_card_kana
import io.github.arseniishub.kanjidojo.vocab_card_kanji
import io.github.arseniishub.kanjidojo.vocab_card_meaning
import io.github.arseniishub.kanjidojo.vocab_card_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun VocabCardScreen(
    navigationState: MainNavigationState,
    screenMode: VocabCardScreenMode,
    cardData: SuggestedVocabCardData,
) {
    LaunchedEffect(Unit) {
        VocabCardResultStorage.resetResult()
    }

    // A fast double tap on the confirm button must not navigate twice: the
    // second navigateBack() would pop the parent screen (deck edit) as well,
    // leaving a stale result in VocabCardResultStorage that crashed the deck
    // edit on its next open.
    val hasLeft = remember { mutableStateOf(false) }

    val viewModel = getMultiplatformViewModel<VocabCardScreenContract.ViewModel>(
        screenMode,
        cardData,
    )
    val screenState = viewModel.state.collectAsState()
    ScreenUI(
        screenState = screenState,
        navigateBack = { navigationState.navigateBack() },
        setResultAndLeave = { result ->
            if (!hasLeft.value) {
                hasLeft.value = true
                VocabCardResultStorage.setResult(result)
                navigationState.navigateBack()
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScreenUI(
    screenState: State<ScreenState>,
    navigateBack: () -> Unit,
    setResultAndLeave: (VocabCardEditResult) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.vocab_card_title),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(Icons.AutoMirrored.Default.ArrowBack, null)
                    }
                },
            )
        },
    ) {
        ScreenContent(it, screenState) { state ->
            VocabCardFields(state)

            Spacer(Modifier.weight(1f))

            var vocabCardDataForSaving by remember { mutableStateOf<VocabCardData?>(null) }
            vocabCardDataForSaving?.let {
                SaveWordDialog(
                    cardData = it,
                    onDismissRequest = { vocabCardDataForSaving = null },
                    onSaved = navigateBack,
                )
            }

            val cardState = state.cardState.value

            if (cardState is VocabCardEditState.Invalid) {
                InvalidStateMessage(cardState.message)
            }

            SaveCardButton(
                mode = state.mode,
                cardState = cardState,
                onSaveForConfirm = { vocabCardDataForSaving = it },
                setResultAndLeave = setResultAndLeave,
            )
        }
    }
}

@Composable
private fun VocabCardFields(state: ScreenState.Loaded) {
    val labelStyle = MaterialTheme.typography.labelMedium
    val textFieldModifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .background(MaterialTheme.colorScheme.surfaceVariant)

    CompactCheckBoxRow(
        text = stringResource(Res.string.vocab_card_kanji),
        checked = state.kanjiEnabled,
    )

    AppListItem {
        AppTextField(
            value = state.kanji.value,
            onValueChange = { state.kanji.value = it },
            readOnly = state.kanjiEnabled.value.not(),
            trailingContent = {
                ReadingSuggestionButton(
                    fieldValue = state.kanji,
                    options = state.kanjiOptions,
                    enabled = state.kanjiOptions.isNotEmpty(),
                )
            },
            modifier = textFieldModifier,
        )
    }

    AppListItem {
        Text(
            text = stringResource(Res.string.vocab_card_kana),
            style = labelStyle,
        )
    }

    AppListItem {
        AppTextField(
            value = state.kana.value,
            onValueChange = { state.kana.value = it },
            trailingContent = {
                ReadingSuggestionButton(
                    fieldValue = state.kana,
                    options = state.kanaOptions,
                    enabled = state.kanaOptions.isNotEmpty(),
                )
            },
            modifier = textFieldModifier,
        )
    }

    AppListItem {
        Text(
            text = stringResource(Res.string.vocab_card_meaning),
            style = labelStyle,
        )
    }

    AppListItem {
        val meaning = state.meaningData.selectedMeaning
        val readOnly = state.meaningData.useDictionaryMeaning.value
        AppTextField(
            value = meaning.value,
            onValueChange = { meaning.value = it },
            readOnly = readOnly,
            trailingContent = {
                MeaningSuggestionButton(
                    fieldValue = meaning,
                    options = state.meaningData.meaningOptions,
                    readOnly = readOnly,
                )
            },
            modifier = textFieldModifier,
        )
    }

    if (state.meaningData.dictionaryMeaning != null) {
        CompactCheckBoxRow(
            text = stringResource(Res.string.vocab_card_dictionary_meaning),
            checked = state.meaningData.useDictionaryMeaning,
        )
    }
}

@Composable
private fun InvalidStateMessage(message: StringResource) {
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(
                horizontal = Dimens.ContentPadding,
                vertical = Dimens.SpacingTiny,
            )
            .fillMaxWidth()
            .wrapContentWidth(),
    )
}

@Composable
private fun SaveCardButton(
    mode: VocabCardScreenMode,
    cardState: VocabCardEditState,
    onSaveForConfirm: (VocabCardData) -> Unit,
    setResultAndLeave: (VocabCardEditResult) -> Unit,
) {
    Button(
        onClick = {
            cardState as VocabCardEditState.Valid
            when (mode) {
                VocabCardScreenMode.Save -> {
                    onSaveForConfirm(cardState.cardData)
                }

                is VocabCardScreenMode.Edit -> {
                    val result = VocabCardEditResult.Existing(
                        cardData = cardState.cardData,
                        dictionaryMeaning = cardState.dictionaryMeaning,
                        index = mode.index,
                    )
                    setResultAndLeave(result)
                }

                is VocabCardScreenMode.EditCard -> {
                    val result = VocabCardEditResult.CardEdit(
                        cardData = cardState.cardData,
                        dictionaryMeaning = cardState.dictionaryMeaning,
                        deckId = mode.deckId,
                        cardId = mode.cardId,
                    )
                    setResultAndLeave(result)
                }

                VocabCardScreenMode.New -> {
                    val result = VocabCardEditResult.New(
                        cardData = cardState.cardData,
                        dictionaryMeaning = cardState.dictionaryMeaning,
                    )
                    setResultAndLeave(result)
                }
            }
        },
        enabled = cardState is VocabCardEditState.Valid,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ContentPaddingSmall + Dimens.SpacingBig),
        colors = ButtonDefaults.neutralButtonColors(),
        shape = MaterialTheme.shapes.medium,
    ) {
        val text = when (mode) {
            VocabCardScreenMode.Save -> stringResource(Res.string.vocab_card_action_save)
            is VocabCardScreenMode.Edit -> stringResource(Res.string.vocab_card_action_edit)
            is VocabCardScreenMode.EditCard -> stringResource(Res.string.vocab_card_action_save)
            VocabCardScreenMode.New -> stringResource(Res.string.vocab_card_action_add)
        }
        Text(text)
    }
}

@Composable
private fun CompactCheckBoxRow(text: String, checked: MutableState<Boolean>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ContentPaddingSmall)
            .clip(MaterialTheme.shapes.medium)
            .clickable { checked.value = checked.value.not() }
            .padding(horizontal = Dimens.SpacingBig, vertical = Dimens.SpacingMid),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f),
        )

        AppCheckBox(checked = checked.value)
    }
}

@Composable
private fun ReadingSuggestionButton(
    fieldValue: MutableState<String>,
    options: List<VocabCardReadingSuggestion>,
    enabled: Boolean = true,
) {
    var expand by remember { mutableStateOf(false) }

    IconButton(
        onClick = { expand = true },
        enabled = options.isNotEmpty() && enabled,
    ) {
        Icon(Icons.Default.ArrowDropDown, null)

        AppDropdownMenu(
            expanded = expand,
            onDismissRequest = { expand = false },
        ) {
            options.forEach {
                AppDropdownMenuItem(
                    onClick = {
                        fieldValue.value = it.reading
                        expand = false
                    },
                ) {
                    when {
                        it.matchingReadings.isEmpty() -> Text(it.reading)
                        else -> Text("${it.reading} [${it.matchingReadings.joinToString()}]")
                    }
                }
            }
        }
    }
}

@Composable
private fun MeaningSuggestionButton(fieldValue: MutableState<String>, options: List<String>, readOnly: Boolean) {
    var expand by remember { mutableStateOf(false) }

    IconButton(
        onClick = { expand = true },
        enabled = options.isNotEmpty() && !readOnly,
    ) {
        Icon(Icons.Default.ArrowDropDown, null)

        AppDropdownMenu(
            expanded = expand,
            onDismissRequest = { expand = false },
        ) {
            options.forEach {
                AppDropdownMenuItem(
                    onClick = {
                        fieldValue.value = it
                        expand = false
                    },
                ) {
                    Text(it)
                }
            }
        }
    }
}

@Composable
private fun ScreenContent(
    scaffoldPaddings: PaddingValues,
    state: State<ScreenState>,
    content: @Composable ColumnScope.(ScreenState.Loaded) -> Unit,
) {
    Crossfade(
        targetState = state.value,
        modifier = Modifier
            .padding(scaffoldPaddings)
            .fillMaxSize(),
    ) {
        when (it) {
            ScreenState.Loading -> FancyLoading(Modifier.fillMaxSize().wrapContentWidth())

            is ScreenState.Loaded -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentWidth()
                    .width(Dimens.ScreenWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Dimens.ContentPadding),
            ) {
                content(it)
            }
        }
    }
}
