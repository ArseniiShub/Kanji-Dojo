data class Asset(
    val fileName: String,
    val url: String?
)

data class AssetLocation(
    val expectedAssets: List<Asset>
)

object AppAssets {

    const val APP_DATA_DATABASE_VERSION = 72
    const val AppDataAssetFileName = "kanji-dojo-data-base.sql"
    const val AppDataAssetHashFileName = "kanji-dojo-data-base.sha256"

    val kanaVoiceOpus = Asset(
        fileName = "ja-JP-Neural2-B.opus",
        url = "https://github.com/ArseniiShub/Kanji-Dojo-Data/releases/download/voice-v1/ja-JP-Neural2-B.opus"
    )

    val kanaVoiceWav = Asset(
        fileName = "ja-JP-Neural2-B.wav",
        url = "https://github.com/ArseniiShub/Kanji-Dojo-Data/releases/download/voice-v1/ja-JP-Neural2-B.wav"
    )

    val CommonAssetsLocation = AssetLocation(
        expectedAssets = listOf(
            Asset(
                fileName = AppDataAssetFileName,
                url = null
            ),
            Asset(
                fileName = AppDataAssetHashFileName,
                url = null
            )
        )
    )

    val AndroidAssetsLocation = AssetLocation(
        expectedAssets = listOf(kanaVoiceOpus)
    )

    val DesktopAssetsLocation = AssetLocation(
        expectedAssets = listOf(kanaVoiceWav)
    )

}
