package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.rememberBottomSheetScaffoldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.core.appData.data.JapaneseWord
import io.github.arseniishub.kanjidojo.core.appData.data.formattedVocabDefinition
import io.github.arseniishub.kanjidojo.core.appData.data.withEncodedText
import io.github.arseniishub.kanjidojo.core.japanese.KanaReading
import io.github.arseniishub.kanjidojo.presentation.common.AppListItemDefaults
import io.github.arseniishub.kanjidojo.presentation.common.FuriganaWordHeadline
import io.github.arseniishub.kanjidojo.presentation.common.MultiplatformBackHandler
import io.github.arseniishub.kanjidojo.presentation.common.clickable
import io.github.arseniishub.kanjidojo.presentation.common.copyCentered
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.theme.Dimens
import io.github.arseniishub.kanjidojo.presentation.common.trackItemPosition
import io.github.arseniishub.kanjidojo.presentation.common.ui.FuriganaText
import io.github.arseniishub.kanjidojo.presentation.common.ui.LocalOrientation
import io.github.arseniishub.kanjidojo.presentation.common.ui.Material3BottomSheetScaffold
import io.github.arseniishub.kanjidojo.presentation.common.ui.Orientation
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.CharacterWritingProgress
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.PracticeAnswer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.PracticeAnswerButtonsContainer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.PracticeAnswerButtonsRow
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.PracticeAnswers
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeExampleWord
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeLayoutConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeReviewState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

@Composable
fun LetterPracticeWritingUI(
    layoutConfiguration: LetterPracticeLayoutConfiguration.WritingLayoutConfiguration,
    reviewState: LetterPracticeReviewState.Writing,
    onNextClick: (PracticeAnswer) -> Unit,
    speakKana: (KanaReading) -> Unit,
    onWordClick: (JapaneseWord) -> Unit,
) {
    val reviewState = rememberUpdatedState(reviewState)

    val infoSectionState = reviewState.asInfoSectionState(layoutConfiguration)
    val wordsBottomSheetState = reviewState.asWordsBottomSheetState()

    val scaffoldState = rememberBottomSheetScaffoldState()
    val coroutineScope = rememberCoroutineScope()

    if (scaffoldState.bottomSheetState.isExpanded) {
        MultiplatformBackHandler {
            coroutineScope.launch { scaffoldState.bottomSheetState.collapse() }
        }
    }

    val expressionSectionCoordinates = remember { MutableSharedFlow<LayoutCoordinates?>(1) }
    val bottomSheetScaffoldCoordinates = remember { MutableSharedFlow<LayoutCoordinates?>(1) }

    val onExpressionSectionCoordinatesUpdate: (LayoutCoordinates?) -> Unit = {
        coroutineScope.launch { expressionSectionCoordinates.emit(it) }
    }
    val onBottomSheetScaffoldCoordinatesUpdate: (LayoutCoordinates) -> Unit = {
        coroutineScope.launch { bottomSheetScaffoldCoordinates.emit(it) }
    }

    val bottomSheetHeight = letterPracticeWritingWordsBottomSheetHeight(
        scaffoldCoordinates = bottomSheetScaffoldCoordinates,
        expressionSectionCoordinates = expressionSectionCoordinates,
    )

    val openBottomSheet: () -> Unit = {
        coroutineScope.launch { scaffoldState.bottomSheetState.expand() }
    }

    val hideBottomSheet: () -> Unit = {
        coroutineScope.launch { scaffoldState.bottomSheetState.collapse() }
    }

    val answersSection: @Composable BoxScope.() -> Unit = {
        AnswerButtons(
            letterWritingButtonsState = reviewState.toAnswerButtonsState(),
            studyCompleted = { reviewState.value.isStudyMode.value = false },
            answerSelected = onNextClick,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    if (LocalOrientation.current == Orientation.Portrait) {
        Material3BottomSheetScaffold(
            scaffoldState = scaffoldState,
            sheetContent = {
                LetterPracticeWritingWordsBottomSheet(
                    state = wordsBottomSheetState,
                    sheetContentHeight = bottomSheetHeight,
                    hideSheet = hideBottomSheet,
                    onWordClick = onWordClick,
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned(onBottomSheetScaffoldCoordinatesUpdate),
        ) {
            val infoSectionBottomPadding = remember { mutableStateOf(0.dp) }

            LetterPracticeWritingInfoSection(
                state = infoSectionState,
                onExpressionsClick = openBottomSheet,
                onExpressionSectionCoordinatesUpdate = onExpressionSectionCoordinatesUpdate,
                speakKana = speakKana,
                extraBottomPaddingState = infoSectionBottomPadding,
                modifier = Modifier.fillMaxSize(),
            )

            LetterPracticeWritingInputSection(
                state = reviewState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .trackItemPosition {
                        infoSectionBottomPadding.value = it.heightFromScreenBottom
                    }
                    .sizeIn(maxWidth = 400.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true),
            )

            answersSection()
        }
    } else {
        val infoSection: @Composable RowScope.() -> Unit = {
            Material3BottomSheetScaffold(
                scaffoldState = scaffoldState,
                sheetContent = {
                    LetterPracticeWritingWordsBottomSheet(
                        state = wordsBottomSheetState,
                        sheetContentHeight = bottomSheetHeight,
                        hideSheet = hideBottomSheet,
                        onWordClick = onWordClick,
                    )
                },
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
                    .onGloballyPositioned(onBottomSheetScaffoldCoordinatesUpdate),
            ) {
                LetterPracticeWritingInfoSection(
                    state = infoSectionState,
                    onExpressionsClick = openBottomSheet,
                    onExpressionSectionCoordinatesUpdate = onExpressionSectionCoordinatesUpdate,
                    speakKana = speakKana,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        val inputSection: @Composable RowScope.() -> Unit = {
            LetterPracticeWritingInputSection(
                state = reviewState,
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
                    .wrapContentSize()
                    .sizeIn(maxWidth = 400.dp)
                    .aspectRatio(1f)
                    .padding(20.dp),
            )
        }

        val (firstSection, secondSection) = when (layoutConfiguration.leftHandedMode) {
            true -> inputSection to infoSection
            false -> infoSection to inputSection
        }

        Box {
            Row(
                modifier = Modifier.fillMaxSize(),
            ) {
                firstSection()

                secondSection()
            }

            answersSection()
        }
    }
}

private sealed interface LetterWritingButtonsState {
    object Hidden : LetterWritingButtonsState
    object StudyButtons : LetterWritingButtonsState
    data class DefaultButtons(val answers: PracticeAnswers, val mistakes: Int) : LetterWritingButtonsState
}

@Composable
private fun State<LetterPracticeReviewState.Writing>.toAnswerButtonsState(): State<LetterWritingButtonsState> =
    remember {
        derivedStateOf {
            val currentState = value
            val writerState = currentState.writerState.value
            val progress = writerState.progress.value

            when {
                progress is CharacterWritingProgress.Completed.Idle -> {
                    if (currentState.isStudyMode.value) {
                        LetterWritingButtonsState.StudyButtons
                    } else {
                        LetterWritingButtonsState.DefaultButtons(
                            answers = currentState.answers,
                            mistakes = progress.mistakes,
                        )
                    }
                }

                else -> LetterWritingButtonsState.Hidden
            }
        }
    }

@Composable
private fun AnswerButtons(
    letterWritingButtonsState: State<LetterWritingButtonsState>,
    studyCompleted: () -> Unit,
    answerSelected: (PracticeAnswer) -> Unit,
    modifier: Modifier,
) {
    val buttonsTransition = updateTransition(letterWritingButtonsState.value)
    buttonsTransition.AnimatedContent(
        transitionSpec = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up) + fadeIn() togetherWith
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down) + fadeOut()
        },
        contentKey = { it !is LetterWritingButtonsState.Hidden },
        modifier = modifier,
    ) { writingButtonsState ->

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            when (writingButtonsState) {
                LetterWritingButtonsState.Hidden -> {
                }

                LetterWritingButtonsState.StudyButtons -> {
                    PracticeAnswerButtonsContainer {
                        Row(
                            modifier = Modifier
                                .padding(AppListItemDefaults.ListItemDefaultPaddings)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(studyCompleted)
                                .width(400.dp)
                                .padding(Dimens.SpacingBig),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMid),
                        ) {
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = resolveString { letterPractice.studyFinishedButton },
                                modifier = Modifier,
                                style = MaterialTheme.typography.bodyLarge.copyCentered(),
                                textAlign = TextAlign.Center,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Default.NavigateNext,
                                contentDescription = null,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(24.dp, 24.dp)
                                    .wrapContentSize(Alignment.CenterStart),
                            )
                        }
                    }
                }

                is LetterWritingButtonsState.DefaultButtons -> {
                    PracticeAnswerButtonsRow(
                        answers = writingButtonsState.answers,
                        onClick = {
                            val updatedAnswer = it.copy(mistakes = writingButtonsState.mistakes)
                            answerSelected(updatedAnswer)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun WritingPracticeVocabHeadline(word: LetterPracticeExampleWord, reveal: Boolean, letter: String) {
    when {
        word.romaji != null -> {
            Text(formattedVocabDefinition(word.romaji, word.word.combinedGlossary()))
        }

        reveal -> {
            FuriganaWordHeadline(
                reading = word.word.reading,
                glossary = word.word.combinedGlossary(),
            )
        }

        else -> {
            val text = formattedVocabDefinition(word.word.reading, word.word.combinedGlossary())
                .withEncodedText(letter)
            FuriganaText(text)
        }
    }
}
