package io.github.arseniishub.kanjidojo.presentation.common.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateValue
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max

private const val ROTATIONS_PER_CYCLE = 5
private const val ROTATION_DURATION = 1332
private const val BASE_ROTATION_ANGLE = 286f
private const val JUMP_ROTATION_ANGLE = 290f
private const val START_ANGLE_OFFSET = -90f
private const val ROTATION_ANGLE_OFFSET = (BASE_ROTATION_ANGLE + JUMP_ROTATION_ANGLE) % 360f
private const val HEAD_AND_TAIL_ANIMATION_DURATION = (ROTATION_DURATION * 0.5).toInt()
private const val HEAD_AND_TAIL_DELAY_DURATION = HEAD_AND_TAIL_ANIMATION_DURATION
private val CircularEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

@Composable
fun TinyCircularProgressBar(strokeWidth: Dp, modifier: Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val stroke = with(LocalDensity.current) {
        Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
    }

    val transition = rememberInfiniteTransition()
    // The current rotation around the circle, so we know where to start the rotation from
    val currentRotation = transition.animateValue(
        0,
        ROTATIONS_PER_CYCLE,
        Int.VectorConverter,
        infiniteRepeatable(
            animation = tween(
                durationMillis = ROTATION_DURATION * ROTATIONS_PER_CYCLE,
                easing = LinearEasing,
            ),
        ),
    )
    // How far forward (degrees) the base point should be from the start point
    val baseRotation = transition.animateFloat(
        0f,
        BASE_ROTATION_ANGLE,
        infiniteRepeatable(
            animation = tween(
                durationMillis = ROTATION_DURATION,
                easing = LinearEasing,
            ),
        ),
    )
    // How far forward (degrees) both the head and tail should be from the base point
    val endAngle = transition.animateFloat(
        0f,
        JUMP_ROTATION_ANGLE,
        infiniteRepeatable(
            animation = keyframes {
                durationMillis = HEAD_AND_TAIL_ANIMATION_DURATION + HEAD_AND_TAIL_DELAY_DURATION
                0f at 0 using CircularEasing
                JUMP_ROTATION_ANGLE at HEAD_AND_TAIL_ANIMATION_DURATION
            },
        ),
    )
    val startAngle = transition.animateFloat(
        0f,
        JUMP_ROTATION_ANGLE,
        infiniteRepeatable(
            animation = keyframes {
                durationMillis = HEAD_AND_TAIL_ANIMATION_DURATION + HEAD_AND_TAIL_DELAY_DURATION
                0f at HEAD_AND_TAIL_DELAY_DURATION using CircularEasing
                JUMP_ROTATION_ANGLE at durationMillis
            },
        ),
    )
    Canvas(modifier) {
        val currentRotationAngleOffset = (currentRotation.value * ROTATION_ANGLE_OFFSET) % 360f

        // How long a line to draw using the start angle as a reference point
        val sweep = abs(endAngle.value - startAngle.value)

        // Offset by the constant offset and the per rotation offset
        val offset = START_ANGLE_OFFSET + currentRotationAngleOffset + baseRotation.value
        drawIndeterminateCircularIndicator(
            startAngle.value + offset,
            strokeWidth.toPx(),
            sweep,
            color,
            stroke,
        )
    }
}

private fun DrawScope.drawCircularIndicator(startAngle: Float, sweep: Float, color: Color, stroke: Stroke) {
    // To draw this circle we need a rect with edges that line up with the midpoint of the stroke.
    // To do this we need to remove half the stroke width from the total diameter for both sides.
    val diameterOffset = stroke.width / 2
    val arcDimen = size.width - 2 * diameterOffset
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(diameterOffset, diameterOffset),
        size = Size(arcDimen, arcDimen),
        style = stroke,
    )
}

private fun DrawScope.drawIndeterminateCircularIndicator(
    startAngle: Float,
    strokeWidth: Float,
    sweep: Float,
    color: Color,
    stroke: Stroke,
) {
    // Length of arc is angle * radius
    // Angle (radians) is length / radius
    // The length should be the same as the stroke width for calculating the min angle
    val squareStrokeCapOffset =
        (180.0 / PI).toFloat() * (strokeWidth / (size.minDimension / 2)) / 2f

    // Adding a square stroke cap draws half the stroke width behind the start point, so we want to
    // move it forward by that amount so the arc visually appears in the correct place
    val adjustedStartAngle = startAngle + squareStrokeCapOffset

    // When the start and end angles are in the same place, we still want to draw a small sweep, so
    // the stroke caps get added on both ends and we draw the correct minimum length arc
    val adjustedSweep = max(sweep, 0.1f)

    drawCircularIndicator(adjustedStartAngle, adjustedSweep, color, stroke)
}
