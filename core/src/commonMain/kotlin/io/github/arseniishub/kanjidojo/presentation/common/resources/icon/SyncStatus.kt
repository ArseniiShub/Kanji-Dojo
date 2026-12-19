package io.github.arseniishub.kanjidojo.presentation.common.resources.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.ImageVector.Builder
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private val CLOUD: PathBuilder.() -> Unit = {
    moveTo(18.62f, 10.24f)
    curveTo(18.00f, 7.13f, 15.28f, 4.80f, 12.00f, 4.80f)
    curveTo(9.40f, 4.80f, 7.14f, 6.28f, 6.02f, 8.44f)
    curveTo(3.31f, 8.72f, 1.20f, 11.02f, 1.20f, 13.80f)
    curveToRelative(0f, 2.98f, 2.42f, 5.40f, 5.40f, 5.40f)
    horizontalLineToRelative(11.70f)
    curveToRelative(2.48f, 0f, 4.50f, -2.02f, 4.50f, -4.50f)
    curveToRelative(0f, -2.38f, -1.85f, -4.30f, -4.19f, -4.46f)
    close()
}

private val GLYPH_CHECK: PathBuilder.() -> Unit = {
    moveTo(8.8f, 12.6f)
    lineTo(11.2f, 15f)
    lineTo(15.4f, 10.4f)
}

private val GLYPH_UPLOAD: PathBuilder.() -> Unit = {
    moveTo(12f, 15.5f)
    lineTo(12f, 9.5f)
    moveTo(9.4f, 12.1f)
    lineTo(12f, 9.5f)
    lineTo(14.6f, 12.1f)
}

private val GLYPH_DOWNLOAD: PathBuilder.() -> Unit = {
    moveTo(12f, 9.5f)
    lineTo(12f, 15.5f)
    moveTo(9.4f, 12.9f)
    lineTo(12f, 15.5f)
    lineTo(14.6f, 12.9f)
}

private val GLYPH_CHECKING: PathBuilder.() -> Unit = {
    moveTo(15.2f, 12.5f)
    curveTo(15.2f, 14.27f, 13.77f, 15.7f, 12f, 15.7f)
    curveTo(10.23f, 15.7f, 8.8f, 14.27f, 8.8f, 12.5f)
    curveTo(8.8f, 10.73f, 10.23f, 9.3f, 12f, 9.3f)
    moveTo(12f, 9.3f)
    lineTo(10.8f, 8.1f)
    moveTo(12f, 9.3f)
    lineTo(10.8f, 10.5f)
}

private val GLYPH_ERROR: PathBuilder.() -> Unit = {
    moveTo(12f, 9f)
    lineTo(12f, 13.2f)
    moveTo(12f, 15.6f)
    lineTo(12f, 15.7f)
}

private val GLYPH_CONFLICT: PathBuilder.() -> Unit = {
    moveTo(9.3f, 15f)
    lineTo(9.3f, 10f)
    moveTo(7.1f, 12.2f)
    lineTo(9.3f, 10f)
    lineTo(11.5f, 12.2f)
    moveTo(14.7f, 10f)
    lineTo(14.7f, 15f)
    moveTo(12.5f, 12.8f)
    lineTo(14.7f, 15f)
    lineTo(16.9f, 12.8f)
}

private val GLYPH_CANCELED: PathBuilder.() -> Unit = {
    moveTo(9.4f, 9.9f)
    lineTo(14.6f, 15.1f)
    moveTo(14.6f, 9.9f)
    lineTo(9.4f, 15.1f)
}

private val GLYPH_DISCONNECT: PathBuilder.() -> Unit = {
    moveTo(4.6f, 4.6f)
    lineTo(19.4f, 19.4f)
}

private fun syncCloudIcon(name: String, glyph: (PathBuilder.() -> Unit)?): ImageVector = Builder(
    name = name,
    defaultWidth = 24.0.dp,
    defaultHeight = 24.0.dp,
    viewportWidth = 24.0f,
    viewportHeight = 24.0f,
).apply {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        CLOUD()
    }
    if (glyph != null) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            glyph()
        }
    }
}.build()

val ExtraIcons.SyncCloudChecking: ImageVector by lazy {
    syncCloudIcon("SyncCloudChecking", GLYPH_CHECKING)
}

val ExtraIcons.SyncCloudCheck: ImageVector by lazy {
    syncCloudIcon("SyncCloudCheck", GLYPH_CHECK)
}

val ExtraIcons.SyncCloudUpload: ImageVector by lazy {
    syncCloudIcon("SyncCloudUpload", GLYPH_UPLOAD)
}

val ExtraIcons.SyncCloudDownload: ImageVector by lazy {
    syncCloudIcon("SyncCloudDownload", GLYPH_DOWNLOAD)
}

val ExtraIcons.SyncCloudError: ImageVector by lazy {
    syncCloudIcon("SyncCloudError", GLYPH_ERROR)
}

val ExtraIcons.SyncCloudConflict: ImageVector by lazy {
    syncCloudIcon("SyncCloudConflict", GLYPH_CONFLICT)
}

val ExtraIcons.SyncCloudCanceled: ImageVector by lazy {
    syncCloudIcon("SyncCloudCanceled", GLYPH_CANCELED)
}

val ExtraIcons.SyncCloudOff: ImageVector by lazy {
    syncCloudIcon("SyncCloudOff", GLYPH_DISCONNECT)
}

val ExtraIcons.SyncCloud: ImageVector by lazy {
    syncCloudIcon("SyncCloud", null)
}
