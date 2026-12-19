package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arseniishub.kanjidojo.core.appData.data.FuriganaString
import io.github.arseniishub.kanjidojo.presentation.common.AutopaddedScrollableColumn
import io.github.arseniishub.kanjidojo.presentation.common.theme.Dimens
import io.github.arseniishub.kanjidojo.presentation.common.ui.FuriganaText
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.FlashcardPracticeAnswerButtonsRow
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.PracticeAnswer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.PracticeAnswers
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceVocab.data.VocabReviewState

@Composable
fun VocabPracticeFlashcardUI(
    reviewState: VocabReviewState.Flashcard,
    answers: PracticeAnswers,
    onRevealAnswerClick: () -> Unit,
    onNextClick: (PracticeAnswer) -> Unit,
    onInfoClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    AutopaddedScrollableColumn(
        modifier = Modifier.fillMaxSize(),
        bottomOverlayContent = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Edit / open details sit right above the SRS answer buttons,
                // hidden until the answer is revealed (as they were in the
                // top bar)
                if (reviewState.showAnswer.value) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 20.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                    ) {
                        IconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }
                        IconButton(onClick = onInfoClick) {
                            Icon(
                                imageVector = Icons.Default.ArrowOutward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
                FlashcardPracticeAnswerButtonsRow(
                    answers = answers,
                    showAnswer = reviewState.showAnswer,
                    onRevealAnswerClick = onRevealAnswerClick,
                    onAnswerClick = onNextClick,
                )
            }
        },
    ) {
        val meaningUI = @Composable {
            Text(
                text = reviewState.meaning,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val wordUI = @Composable { furigana: FuriganaString, revealed: Boolean ->
            val (word, reading) = furigana.splitWordAndReading()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FuriganaText(
                    furiganaString = word,
                    textStyle = MaterialTheme.typography.displayLarge,
                    // Tighter line height to reduce the space above and
                    // below the furigana
                    annotationTextStyle = MaterialTheme.typography.bodyLarge.copy(lineHeight = 18.sp),
                    // The furigana space is always laid out (transparent
                    // before the reveal) so the word stays in place when
                    // the annotations appear
                    annotationColor = if (revealed) null else Color.Transparent,
                )
                if (revealed && reading != null) {
                    Text(
                        text = reading,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }

        val sentenceUI: @Composable (Boolean) -> Unit = @Composable { showTranslation: Boolean ->
            reviewState.exampleSentence?.let {
                Spacer(Modifier.height(Dimens.SpacingBig))
                SelectionContainer {
                    if (showTranslation) {
                        FuriganaText(
                            it.furigana,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                            modifier = Modifier.width(Dimens.ScreenWidth),
                        )
                    } else {
                        Text(
                            text = it.text,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(Dimens.ScreenWidth),
                        )
                    }
                }
                if (showTranslation) {
                    SelectionContainer {
                        Text(
                            text = it.translation,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(Dimens.ScreenWidth),
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (reviewState.showMeaningInFront) {
                meaningUI()

                if (reviewState.showAnswer.value) {
                    Spacer(Modifier.height(8.dp))
                    wordUI(reviewState.reading, true)
                    sentenceUI(true)
                }
            } else {
                wordUI(reviewState.reading, reviewState.showAnswer.value)

                if (reviewState.showAnswer.value) {
                    Spacer(Modifier.height(Dimens.SpacingMid))
                    meaningUI()
                }

                sentenceUI(reviewState.showAnswer.value)
            }
        }
    }
}

/**
 * Splits the reading into the word itself and the trailing kana reading
 * appended in brackets by [io.github.arseniishub.kanjidojo.core.appData.data.formattedKanaReading]
 * (e.g. `気にする【きにする】` -> word `気にする`, reading `きにする`),
 * so the reading can be rendered smaller, on a line below the word.
 * The brackets are a disambiguation for the inline form and are dropped
 * once the reading gets a dedicated line.
 */
private fun FuriganaString.splitWordAndReading(): Pair<FuriganaString, String?> {
    val compounds = this.compounds
    val reading = compounds.lastOrNull()?.takeIf {
        it.text.length >= 2 && it.text.startsWith("【") && it.text.endsWith("】")
    } ?: return this to null
    return FuriganaString(compounds.dropLast(1)) to reading.text.removeSurrounding("【", "】")
}
