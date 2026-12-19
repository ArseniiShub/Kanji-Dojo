package io.github.arseniishub.kanjidojo.presentation.preview.screen

import android.annotation.SuppressLint
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import io.github.arseniishub.kanjidojo.presentation.common.theme.AppTheme
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.GeneralDashboardScreenContract
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.GeneralDashboardScreenUI
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.GeneralDashboardStats
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.StudyTarget
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.StudyTargetProgress
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.home.screen.generalDashboard.StudyTargetState

@SuppressLint("UnrememberedMutableState")
@Preview(device = Devices.PIXEL_TABLET)
@Composable
private fun Preview() {
    AppTheme {
        Surface {
            GeneralDashboardScreenUI(
                state = rememberUpdatedState(
                    GeneralDashboardScreenContract.ScreenState.Loaded(
                        studyTargets = mutableStateOf(
                            listOf(
                                StudyTargetState(
                                    studyTarget = StudyTarget.LetterWriting,
                                    enabled = true,
                                    progress = StudyTargetProgress.NoDecks,
                                ),
                            ),
                        ),
                        stats = GeneralDashboardStats(
                            currentStreak = 1,
                            longestStreak = 1,
                            reviewsToday = 1,
                        ),
                    ),
                ),
                navigateToDailyLimitConfiguration = {},
                navigateToCreateLetterDeck = {},
                navigateToCreateVocabDeck = {},
                navigateToLetterPractice = {},
                navigateToVocabPractice = {},

            )
        }
    }
}
