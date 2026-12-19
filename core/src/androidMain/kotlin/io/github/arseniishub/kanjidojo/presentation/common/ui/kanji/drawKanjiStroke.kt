package io.github.arseniishub.kanjidojo.presentation.common.ui.kanji

import android.graphics.Matrix
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope

actual fun DrawScope.drawKanjiStroke(path: Path, color: Color, width: Float, drawProgress: Float?) {
    val kanjiScale = size.maxDimension / KANJI_SIZE

    val matrix = Matrix()
    matrix.setScale(kanjiScale, kanjiScale)

    val androidScaledPath = android.graphics.Path()
    path.asAndroidPath().apply { transform(matrix, androidScaledPath) }
    val scaledPath = androidScaledPath.asComposePath()

    val pathEffect = drawProgress?.let { progress ->
        val pathLength = PathMeasure().apply { setPath(scaledPath, false) }.length
        PathEffect.dashPathEffect(floatArrayOf(pathLength * progress, Float.MAX_VALUE))
    }

    drawPath(
        path = scaledPath,
        color = color,
        alpha = color.alpha,
        style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = width * kanjiScale,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = pathEffect,
        ),
    )
}
