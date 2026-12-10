package ua.syt0r.kanji.presentation.screen.main.screen.info.use_case

import ua.syt0r.kanji.core.srs.use_case.MakeSrsCardDueUseCase
import ua.syt0r.kanji.core.user_data.preferences.PreferencesContract
import ua.syt0r.kanji.presentation.common.ScreenVocabPracticeType
import ua.syt0r.kanji.presentation.screen.main.screen.info.InfoScreenContract

/**
 * Makes the word due in the selected deck: resolves the deck entry's SRS key for
 * the practice type selected on the Vocab tab (the same one the dashboard counts)
 * and rewrites its schedule to be due in the next daily session.
 */
class InfoMakeDeckEntryDueUseCase(
    private val appPreferences: PreferencesContract.AppPreferences,
    private val makeSrsCardDueUseCase: MakeSrsCardDueUseCase
) : InfoScreenContract.MakeDeckEntryDueUseCase {

    override suspend fun invoke(entryId: Long) {
        val practiceType = ScreenVocabPracticeType
            .from(appPreferences.vocabDashboardPracticeType.get())
            .dataType
        makeSrsCardDueUseCase(practiceType.toSrsKey(entryId))
    }

}
