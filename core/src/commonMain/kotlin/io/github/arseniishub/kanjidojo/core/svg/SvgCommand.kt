package io.github.arseniishub.kanjidojo.core.svg

data class Point(val x: Float, val y: Float)

sealed class SvgCommand {

    abstract val isAbsoluteCoordinates: Boolean

    data class MoveTo(override val isAbsoluteCoordinates: Boolean, val point: Point) : SvgCommand() {

        companion object {
            const val POINTS_REQUIRED = 1
        }
    }

    data class CubicBezierCurve(
        override val isAbsoluteCoordinates: Boolean,
        val point1: Point,
        val point2: Point,
        val point3: Point,
    ) : SvgCommand() {

        companion object {
            const val POINTS_REQUIRED = 3
        }
    }

    data class QuadraticBezierCurve(override val isAbsoluteCoordinates: Boolean, val point1: Point, val point2: Point) :
        SvgCommand() {

        companion object {
            const val POINTS_REQUIRED = 2
        }
    }
}
