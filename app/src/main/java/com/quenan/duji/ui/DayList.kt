package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.quenan.duji.R
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DaySummary
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.abs
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.dayList(
    days: LazyPagingItems<DaySummary>,
    environment: DayEnvironment,
    scheduleError: Boolean,
    onAddDay: () -> Unit,
    onRetrySchedule: () -> Unit,
) {
    val loadError = days.loadState.refresh is LoadState.Error
    if (loadError || scheduleError) {
        item(key = "day_error") {
            DayReadError {
                if (loadError) days.retry()
                onRetrySchedule()
            }
        }
    }
    if (days.itemCount == 0 && !loadError) {
        if (days.loadState.refresh is LoadState.Loading) {
            item(key = "day_initial_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().fillParentMaxHeight(0.75f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            emptyState(
                title = R.string.those_days_empty,
                description = R.string.those_days_empty_description,
                icon = MiuixIcons.Symbol.Years,
                actionLabel = R.string.add_day,
                onAction = onAddDay,
            )
        }
    } else if (days.itemCount > 0) {
        item(key = "day_top_space") { Spacer(Modifier.height(UiSpacing.cardGap)) }
    }
    items(count = days.itemCount, key = days.itemKey { it.event.id }, contentType = { "day" }) { index ->
        days[index]?.let { DayEventCard(it, environment) }
    }
    when (days.loadState.append) {
        is LoadState.Error -> item(key = "day_append_error") { DayReadError(days::retry) }
        is LoadState.Loading -> item(key = "day_loading_more") {
            Text(
                stringResource(R.string.loading_days),
                modifier = Modifier.padding(
                    horizontal = UiSpacing.pageHorizontal + UiSpacing.cardContent,
                    vertical = UiSpacing.itemGap,
                ),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        else -> Unit
    }
}

@Composable
private fun DayReadError(onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
            .padding(vertical = UiSpacing.cardGap),
        insideMargin = PaddingValues(UiSpacing.cardContent),
    ) {
        Text(stringResource(R.string.day_read_failed))
        TextButton(text = stringResource(R.string.retry), onClick = onRetry)
    }
}

@Composable
private fun DayEventCard(summary: DaySummary, environment: DayEnvironment) {
    val event = summary.event
    val difference = event.nextOccurrenceEpochDay - environment.today.toEpochDay()
    val count = abs(difference) + if (event.includeStartDay) 1 else 0
    val background = event.color?.let { Color(it).compositeOver(MiuixTheme.colorScheme.surfaceContainer) }
        ?: MiuixTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
            .padding(bottom = UiSpacing.cardGap).semantics(mergeDescendants = true) {},
        insideMargin = PaddingValues(horizontal = UiSpacing.cardContent, vertical = UiSpacing.itemGap),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            event.emoji?.let {
                Text(
                    text = it,
                    fontSize = 28.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(end = UiSpacing.itemGap),
                )
            }
            Row(
                modifier = Modifier.weight(1f).padding(end = UiSpacing.itemGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = event.name,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MiuixTheme.textStyles.main,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(if (difference < 0) R.string.day_elapsed else R.string.day_remaining),
                    modifier = Modifier.padding(start = UiSpacing.compactGap),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            DayCountBadge(count, background)
        }
    }
}

@Composable
private fun DayCountBadge(count: Long, background: Color) {
    val contentColor = StatusColors.eventContent(background)
    val numberStyle = MiuixTheme.textStyles.title3.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        fontFeatureSettings = "tnum",
    )
    val textMeasurer = rememberTextMeasurer()
    val numberWidth = remember(textMeasurer, numberStyle) {
        textMeasurer.measure("00000", style = numberStyle, maxLines = 1).size.width
    }
    Row(
        modifier = Modifier.squircleBackground(background, 12.dp)
            .padding(horizontal = UiSpacing.inlineGap, vertical = UiSpacing.itemGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = count.toString(),
            modifier = Modifier.width(with(LocalDensity.current) { numberWidth.toDp() }),
            style = numberStyle,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = stringResource(R.string.day_unit),
            style = MiuixTheme.textStyles.body2,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}
