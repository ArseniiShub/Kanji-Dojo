package io.github.arseniishub.kanjidojo.core.sync

import io.github.arseniishub.kanjidojo.core.file.PlatformFile

interface SyncBackupFileProvider {
    operator fun invoke(): PlatformFile
}
