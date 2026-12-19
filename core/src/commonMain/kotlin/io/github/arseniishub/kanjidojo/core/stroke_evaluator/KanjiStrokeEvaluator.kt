package io.github.arseniishub.kanjidojo.core.stroke_evaluator

import androidx.compose.ui.graphics.Path

interface KanjiStrokeEvaluator {
    fun areStrokesSimilar(first: Path, second: Path): Boolean
}