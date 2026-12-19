package io.github.arseniishub.kanjidojo.presentation.common.ui.kanji

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import io.github.arseniishub.kanjidojo.core.lerpTo
import io.github.arseniishub.kanjidojo.core.svg.SvgCommandParser
import io.github.arseniishub.kanjidojo.core.svg.SvgPathCreator
import io.github.arseniishub.kanjidojo.presentation.common.ExcludeNavigationGesturesModifier

const val KANJI_SIZE = 109
const val STROKE_WIDTH = 3f

@Composable
fun defaultStrokeColor(): Color {
    return MaterialTheme.colorScheme.onSurface
}

@Composable
fun Kanji(
    strokes: List<Path>,
    modifier: Modifier = Modifier,
    strokeColor: Color = defaultStrokeColor(),
    stokeWidth: Float = STROKE_WIDTH
) {
    Canvas(modifier) {
        strokes.forEach { drawKanjiStroke(it, strokeColor, stokeWidth) }
    }
}

@Composable
fun Kanji(
    strokes: State<List<Path>>,
    modifier: Modifier = Modifier,
    strokeColor: Color = defaultStrokeColor(),
    stokeWidth: Float = STROKE_WIDTH
) {
    Canvas(modifier) {
        strokes.value.forEach { drawKanjiStroke(it, strokeColor, stokeWidth) }
    }
}

@Composable
fun Stroke(
    path: Path,
    modifier: Modifier = Modifier,
    color: Color = defaultStrokeColor(),
    stokeWidth: Float = STROKE_WIDTH
) {
    Canvas(modifier) {
        clipRect { drawKanjiStroke(path, color, stokeWidth) }
    }
}

class StrokeInputState(
    val keepLastDrawnStroke: Boolean
) {

    val internalShowStroke = mutableStateOf(keepLastDrawnStroke)
    val internalPath = mutableStateOf(Path(), neverEqualPolicy())
    val internalDrawAreaSize = mutableStateOf(0)

    fun hideStroke() {
        internalShowStroke.value = false
    }

}

@Composable
fun rememberStrokeInputState(
    keepLastDrawnStroke: Boolean = false
): StrokeInputState {
    return remember { StrokeInputState(keepLastDrawnStroke) }
}

@Composable
fun StrokeInput(
    onUserPathDrawn: (Path) -> Unit,
    state: StrokeInputState = rememberStrokeInputState(),
    modifier: Modifier = Modifier,
    color: Color = defaultStrokeColor(),
    stokeWidth: Float = STROKE_WIDTH
) {

    Canvas(
        modifier = modifier
            .then(ExcludeNavigationGesturesModifier)
            .onGloballyPositioned { state.internalDrawAreaSize.value = it.size.height }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        val areaSize = state.internalDrawAreaSize.value
                        state.internalPath.value = Path().apply {
                            moveTo(
                                it.x / areaSize * KANJI_SIZE,
                                it.y / areaSize * KANJI_SIZE
                            )
                        }
                        state.internalShowStroke.value = true
                    },
                    onDrag = { _, dragAmount ->
                        val areaSize = state.internalDrawAreaSize.value
                        state.internalPath.value = state.internalPath.value.apply {
                            relativeLineTo(
                                dragAmount.x / areaSize * KANJI_SIZE,
                                dragAmount.y / areaSize * KANJI_SIZE
                            )
                        }
                    },
                    onDragEnd = {
                        onUserPathDrawn(state.internalPath.value)
                        if (!state.keepLastDrawnStroke) {
                            state.internalShowStroke.value = false
                        }
                    }
                )
            }
    ) {
        if (state.internalShowStroke.value) {
            clipRect {
                drawKanjiStroke(
                    path = state.internalPath.value,
                    color = color,
                    width = stokeWidth
                )
            }
        }
    }

}

@Composable
fun AnimatedStroke(
    fromPath: Path,
    toPath: Path,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    strokeColor: Color = defaultStrokeColor(),
    stokeWidth: Float = STROKE_WIDTH
) {
    Canvas(modifier) {
        val path = fromPath.lerpTo(toPath, progress())
        drawKanjiStroke(path, strokeColor, stokeWidth)
    }
}

expect fun DrawScope.drawKanjiStroke(
    path: Path,
    color: Color,
    width: Float,
    drawProgress: Float? = null
)

fun parseKanjiStrokes(strokes: List<String>): List<Path> {
    return strokes.map { SvgCommandParser.parse(it) }
        .map { SvgPathCreator.convert(it) }
}
