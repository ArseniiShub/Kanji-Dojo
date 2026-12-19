package io.github.arseniishub.kanjidojo.core.notification

import android.app.ActivityManager
import io.github.arseniishub.kanjidojo.core.logger.Logger
import io.github.arseniishub.kanjidojo.core.srs.LetterSrsManager
import io.github.arseniishub.kanjidojo.core.srs.VocabSrsManager
import io.github.arseniishub.kanjidojo.core.userData.preferences.PreferencesContract

class ReminderNotificationHandleScheduledActionUseCase(
    private val activityManager: ActivityManager,
    private val letterSrsManager: LetterSrsManager,
    private val vocabSrsManager: VocabSrsManager,
    private val notificationManager: ReminderNotificationContract.Manager,
    private val appPreferences: PreferencesContract.AppPreferences,
    private val scheduler: ReminderNotificationContract.Scheduler,
) : ReminderNotificationContract.HandleScheduledActionUseCase {

    override suspend fun handle() {
        showNotification()
        scheduleNextNotification()
    }

    private suspend fun showNotification() {
        val isInForeground = activityManager.appTasks.isNotEmpty()
        if (isInForeground) return

        if (!appPreferences.dailyLimitEnabled.get()) {
            notificationManager.showNotification()
            return
        }

        val letterSrsData = letterSrsManager.getDecks()
        val vocabSrsData = vocabSrsManager.getDecks()
        val leftoversList = listOf(letterSrsData.dailyProgress, vocabSrsData.dailyProgress)
            .map { it.totalLeftover }
        val newLeft = leftoversList.sumOf { it.new }
        val dueLeft = leftoversList.sumOf { it.due }

        Logger.d("Preparing to show notification: leftoversList[$leftoversList]")
        if (newLeft > 0 || dueLeft > 0) {
            notificationManager.showNotification(
                new = newLeft,
                due = dueLeft,
            )
        }
    }

    private suspend fun scheduleNextNotification() {
        val time = appPreferences.reminderTime.get()
        scheduler.scheduleNotification(time)
    }
}
