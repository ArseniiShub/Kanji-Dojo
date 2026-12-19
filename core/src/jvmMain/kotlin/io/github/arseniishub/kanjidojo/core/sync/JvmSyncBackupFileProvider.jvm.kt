package io.github.arseniishub.kanjidojo.core.sync

import io.github.arseniishub.kanjidojo.core.file.PlatformFile
import io.github.arseniishub.kanjidojo.core.getUserDataDirectory
import java.io.File

class JvmSyncBackupFileProvider : SyncBackupFileProvider {
    override fun invoke() = PlatformFile(
        javaFile = File(getUserDataDirectory(), "sync_backup.zip"),
    )
}
