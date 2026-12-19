package io.github.arseniishub.kanjidojo.presentation.screen.main.screen.practiceCommon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.arseniishub.kanjidojo.Res
import io.github.arseniishub.kanjidojo.practice_summary_button
import io.github.arseniishub.kanjidojo.practice_summary_empty
import io.github.arseniishub.kanjidojo.practice_summary_header_reviews
import io.github.arseniishub.kanjidojo.practice_summary_header_time
import io.github.arseniishub.kanjidojo.practice_summary_item_insights
import io.github.arseniishub.kanjidojo.presentation.common.AppListItem
import io.github.arseniishub.kanjidojo.presentation.common.AppListItemDefaults
import io.github.arseniishub.kanjidojo.presentation.common.MultiplatformDialog
import io.github.arseniishub.kanjidojo.presentation.common.resources.string.resolveString
import io.github.arseniishub.kanjidojo.presentation.common.theme.neutralButtonColors
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeSummaryContainer(
    practiceDuration: Duration,
    summaryItemsCount: Int,
    onFinishClick: () -> Unit,
    extraHeaderContent: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize()
            .wrapContentSize()
            .widthIn(max = 400.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppListItem(
                headlineContent = {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        PracticeSummaryInfoLabel(
                            title = stringResource(Res.string.practice_summary_header_time),
                            data = resolveString {
                                commonPractice.summaryTimeSpentValue(practiceDuration)
                            },
                        )

                        PracticeSummaryInfoLabel(
                            title = stringResource(Res.string.practice_summary_header_reviews),
                            data = summaryItemsCount.toString(),
                        )

                        extraHeaderContent()
                    }
                },
            )

            HorizontalDivider()

            content()

            HorizontalDivider()
        }

        Button(
            onClick = onFinishClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppListItemDefaults.ExtraPaddings),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.neutralButtonColors(),
        ) {
            Text(stringResource(Res.string.practice_summary_button))
        }
    }
}

@Composable
fun PracticeSummaryEmptyList() {
    Text(
        text = stringResource(Res.string.practice_summary_empty),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 50.dp)
            .wrapContentSize(),
    )
}

@Composable
fun RowScope.PracticeSummaryInfoLabel(title: String, data: String) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = data,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun PracticeSummaryItem(
    index: Int,
    header: @Composable () -> Unit,
    totalReviews: Deferred<Int>,
    nextInterval: Duration,
    onClick: () -> Unit,
) {
    AppListItem(
        leadingContent = { Text(index.plus(1).toString()) },
        onClick = onClick,
        headlineContent = header,
        supportingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Insights,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )

                Text(
                    text = stringResource(
                        Res.string.practice_summary_item_insights,
                        totalReviews.getCompleted().toString(),
                        resolveString { commonPractice.formattedSrsInterval(nextInterval) },
                    ),
                    fontSize = 12.sp,
                )
            }
        },
        trailingContent = { Icon(Icons.AutoMirrored.Default.NavigateNext, null) },
    )
}

@Composable
fun PracticeEarlyFinishDialog(onDismissRequest: () -> Unit, onConfirmClick: () -> Unit) {
    val strings = resolveString { commonPractice }

    MultiplatformDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = strings.earlyFinishDialogTitle,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        content = {
            Text(
                text = strings.earlyFinishDialogMessage,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        buttons = {
            TextButton(onClick = onDismissRequest) {
                Text(text = strings.earlyFinishDialogCancelButton)
            }
            TextButton(onClick = onConfirmClick) {
                Text(text = strings.earlyFinishDialogAcceptButton)
            }
        },
    )
}
