package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import io.github.arseniishub.kanjidojo.presentation.common.AppListItem
import io.github.arseniishub.kanjidojo.presentation.common.plainTextClipEntry
import io.github.arseniishub.kanjidojo.presentation.common.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.Copy
import io.github.arseniishub.kanjidojo.presentation.common.resources.icon.ExtraIcons
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.theme.extraColorScheme
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.AnimatedKanji
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.KanjiBackground
import io.github.arseniishub.kanjidojo.presentation.common.ui.kanji.KanjiReadingsContainer
import io.github.arseniishub.kanjidojo.presentation.screen.main.screen.info.LetterInfoData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LetterInfoKanaHeading(data: LetterInfoData.Kana) {
    AppListItem(
        headlineContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatableCharacter(data.strokes)

                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val readings = data.reading.let {
                            if (it.alternative != null) {
                                listOf(it.nihonShiki) + it.alternative
                            } else {
                                listOf(it.nihonShiki)
                            }
                        }

                        val messages = listOf(
                            data.kanaSystem.resolveString(),
                            resolveString { info.romajiMessage(readings) },
                        )

                        Text(
                            text = messages.joinToString("\n"),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                        )

                        CopyButton(data.character)
                    }
                }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LetterInfoKanjiHeading(data: LetterInfoData.Kanji, onAddToDeckClick: () -> Unit) {
    AppListItem(
        headlineContent = {
            Column(
                modifier = Modifier,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                ) {
                    AnimatableCharacter(strokes = data.strokes)

                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        val messages = listOfNotNull(
                            data.grade?.let { resolveString { info.gradeMessage(it) } },
                            data.jlptLevel?.let { resolveString { info.jlptMessage(it) } },
                            data.frequency?.let { resolveString { info.frequencyMessage(it) } },
                        )

                        if (messages.isNotEmpty()) {
                            Text(
                                text = messages.joinToString("\n"),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }

                    Column {
                        CopyButton(data.character)
                        IconButton(
                            onClick = onAddToDeckClick,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = resolveString { info.addLettersToDeckButton },
                            )
                        }
                    }
                }

                if (data.meanings.isNotEmpty()) {
                    Text(
                        text = data.meanings.joinToString(),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }

                KanjiReadingsContainer(
                    on = data.on,
                    kun = data.kun,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

@Composable
private fun AnimatableCharacter(strokes: List<Path>) {
    Column {
        Card(
            modifier = Modifier.size(120.dp),
            elevation = CardDefaults.elevatedCardElevation(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                KanjiBackground(Modifier.fillMaxSize())

                AnimatedKanji(
                    strokes = strokes,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Text(
            text = resolveString { info.strokesMessage(strokes.size) },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .padding(top = 4.dp)
                .align(Alignment.CenterHorizontally),
        )
    }
}

private const val COPY_ANIMATION_DURATION = 800L

@Composable
private fun CopyButton(copyData: String, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    var copying by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        snapshotFlow { copying }
            .filter { it }
            .collect {
                delay(COPY_ANIMATION_DURATION)
                copying = false
            }
    }

    IconButton(
        onClick = {
            coroutineScope.launch { clipboard.setClipEntry(plainTextClipEntry(copyData)) }
            copying = true
        },
        modifier = modifier,
    ) {
        AnimatedContent(
            targetState = copying,
            transitionSpec = { fadeIn() + scaleIn() togetherWith fadeOut() + scaleOut() },
        ) {
            if (it) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .background(MaterialTheme.extraColorScheme.success, CircleShape)
                        .size(24.dp)
                        .padding(2.dp),
                )
            } else {
                Icon(ExtraIcons.Copy, null)
            }
        }
    }
}
