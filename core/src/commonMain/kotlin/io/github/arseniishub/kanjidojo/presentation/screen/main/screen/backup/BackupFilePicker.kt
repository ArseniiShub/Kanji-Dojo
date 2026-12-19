package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.backup

import kotlin.time.Clock
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import io.github.arseniishub.kanjidojo.core.file.PlatformFile


sealed interface FilePickResult {
    data class Picked(val file: PlatformFile) : FilePickResult
    object Canceled : FilePickResult
}

const val BACKUP_MIME_TYPE = "application/zip"
fun getDefaultBackupFileName(): String {
    val currentTime = Clock.System.now().toLocalDateTime(TimeZoneContext.System.currentTimeZone())
        .run { "$year-${month.number}-$day-$hour-$minute" }
    return "kanji-dojo-backup-${currentTime}.zip"
}
