package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.useCase

import kotlinx.coroutines.CoroutineScope
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.CharacterWriterConfiguration
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon.DefaultCharacterWriterState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeItemData
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeQueueItemDescriptor
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeQueueState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.LetterPracticeReviewState
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceLetter.data.WritingPracticeInputMode

interface GetLetterPracticeReviewStateUseCase {
    operator fun invoke(queueState: LetterPracticeQueueState.Review): LetterPracticeReviewState
}

class DefaultGetLetterPracticeReviewStateUseCase(
    private val characterWriterCoroutineScope: CoroutineScope
) : GetLetterPracticeReviewStateUseCase {

    override fun invoke(queueState: LetterPracticeQueueState.Review): LetterPracticeReviewState {
        return when (val descriptor = queueState.descriptor) {
            is LetterPracticeQueueItemDescriptor.Writing -> {
                val data = queueState.data as LetterPracticeItemData.WritingData
                LetterPracticeReviewState.Writing(
                    layout = descriptor.layoutConfiguration,
                    itemData = data,
                    answers = queueState.answers,
                    studyWriterState = when (
                        descriptor.shouldStudy && queueState.currentItemRepeat == 0
                    ) {
                        true -> DefaultCharacterWriterState(
                            coroutineScope = characterWriterCoroutineScope,
                            strokeEvaluator = descriptor.evaluator,
                            character = descriptor.character,
                            strokes = data.strokes,
                            configuration = CharacterWriterConfiguration.StrokeInput(isStudyMode = true)
                        )

                        false -> null
                    },
                    reviewWriterState = DefaultCharacterWriterState(
                        coroutineScope = characterWriterCoroutineScope,
                        strokeEvaluator = descriptor.evaluator,
                        character = descriptor.character,
                        strokes = data.strokes,
                        configuration = when (descriptor.inputMode) {
                            WritingPracticeInputMode.Stroke -> {
                                CharacterWriterConfiguration.StrokeInput(isStudyMode = false)
                            }

                            WritingPracticeInputMode.Character -> CharacterWriterConfiguration.CharacterInput
                        }
                    )
                )
            }

            is LetterPracticeQueueItemDescriptor.Reading -> {
                LetterPracticeReviewState.Reading(
                    layout = descriptor.layoutConfiguration,
                    itemData = queueState.data as LetterPracticeItemData.ReadingData,
                    answers = queueState.answers
                )
            }
        }
    }
}