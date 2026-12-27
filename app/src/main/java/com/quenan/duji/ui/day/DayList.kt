package com.quenan.duji.ui

import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import com.quenan.duji.R
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayListItem
import com.quenan.duji.data.settings.DayViewMode
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.abs
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.utils.PressFeedbackType

internal fun LazyListScope.dayList(
    days: DayListPresentation,
    environment: DayEnvironment,
    countLayout: DayCountLayout,
    viewMode: DayViewMode,
    scheduleError: Boolean,
    onAddDay: () -> Unit,
    onRetrySchedule: () -> Unit,
    onOpenDay: (Long) -> Unit,
    onLongPressDay: (DayListItem, Rect) -> Unit,
    searchResult: Boolean = false,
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
                title = if (searchResult) R.string.days_search_empty else R.string.those_days_empty,
                description = if (searchResult) R.string.days_search_empty_description else R.string.those_days_empty_description,
                icon = MiuixIcons.Symbol.Years,
                actionLabel = if (searchResult) null else R.string.add_day,
                onAction = if (searchResult) null else onAddDay,
            )
        }
    } else if (days.itemCount > 0) {
        item(key = "day_top_space") { Spacer(Modifier.height(UiSpacing.cardGap)) }
    }
    if (viewMode == DayViewMode.CALENDAR) {
        val pinnedCount = days.snapshot.items.indexOfFirst { it?.pinned != true }
            .let { if (it < 0) days.itemCount else it }
        dayCalendarRows(days, 0, pinnedCount, environment, onOpenDay, onLongPressDay)
        if (pinnedCount > 0 && pinnedCount < days.itemCount) {
            item(key = "day_pinned_divider") { DayPinnedDivider() }
        }
        dayCalendarRows(days, pinnedCount, days.itemCount - pinnedCount, environment, onOpenDay, onLongPressDay)
    } else {
        items(count = days.itemCount, key = days::itemKey, contentType = { "day" }) { index ->
            days[index]?.let { event ->
                if (index > 0 && !event.pinned && days.snapshot.items[index - 1]?.pinned == true) {
                    DayPinnedDivider()
                }
                DayEventCard(event, environment, countLayout, onOpenDay, onLongPressDay)
            }
        }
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

private fun LazyListScope.dayCalendarRows(
    days: DayListPresentation,
    start: Int,
    count: Int,
    environment: DayEnvironment,
    onOpenDay: (Long) -> Unit,
    onLongPressDay: (DayListItem, Rect) -> Unit,
) {
    items(
        count = (count + 1) / 2,
        key = { "day_calendar_${days.itemKey(start + it * 2)}" },
        contentType = { "day_calendar_row" },
    ) { row ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
                .padding(bottom = UiSpacing.cardGap),
        ) {
            repeat(2) { column ->
                if (column > 0) Spacer(Modifier.width(UiSpacing.cardGap))
                val index = start + row * 2 + column
                val event = if (index < start + count) days[index] else null
                if (event != null) {
                    DayCalendarTile(event, environment, Modifier.weight(1f), onOpenDay, onLongPressDay)
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DayPinnedDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = UiSpacing.section)
            .padding(top = UiSpacing.compactGap, bottom = UiSpacing.cardContent),
        thickness = 1.dp,
    )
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
internal fun DayEventCard(
    event: DayListItem,
    environment: DayEnvironment,
    countLayout: DayCountLayout,
    onOpenDay: (Long) -> Unit,
    onLongPressDay: (DayListItem, Rect) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
        .padding(bottom = UiSpacing.cardGap),
) {
    var bounds by remember(event.id) { mutableStateOf(Rect.Zero) }
    val difference = event.nextOccurrenceEpochDay - environment.today.toEpochDay()
    val count = abs(difference) + if (event.includeStartDay) 1 else 0
    val textStyle = MiuixTheme.textStyles.main
    val eventColor = StatusColors.eventColor(event.color)
    val nameBackground = event.nameBackgroundColor?.let { Color(it) } ?: Color.Transparent
    val nameBaseline = remember(event.id) { mutableIntStateOf(0) }
    val gradient = remember(eventColor) {
        eventColor.takeIf { it.alpha > 0f }?.let { color ->
            Brush.horizontalGradient(
                0f to color.copy(alpha = color.alpha * 0.24f),
                0.65f to color.copy(alpha = 0f),
                1f to color.copy(alpha = 0f),
            )
        }
    }
    Card(
        modifier = modifier
            .dayItemMenuSource(event.id)
            .onGloballyPositioned { bounds = it.boundsInWindow() }
            .semantics(mergeDescendants = true) {},
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = { onOpenDay(event.id) },
        onLongPress = { onLongPressDay(event, bounds) },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .then(if (gradient != null) Modifier.background(gradient) else Modifier)
                .padding(horizontal = UiSpacing.cardContent, vertical = UiSpacing.dayItemVertical),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            event.emoji?.let {
                Text(
                    text = it,
                    style = textStyle,
                    maxLines = 1,
                    modifier = Modifier.padding(end = UiSpacing.itemGap),
                )
            }
            Box(Modifier.weight(1f).padding(end = UiSpacing.itemGap)) {
                Row(
                    modifier = Modifier
                        .then(if (nameBackground.alpha > 0f) Modifier
                            .onGloballyPositioned {
                                val baseline = it[FirstBaseline]
                                nameBaseline.intValue = if (baseline == AlignmentLine.Unspecified) it.size.height else baseline
                            }
                            .drawWithCache {
                                val bottom = nameBaseline.intValue.toFloat().coerceIn(0f, size.height) +
                                    UiSpacing.dayNameBackgroundOffset.toPx()
                                val height = UiSpacing.dayNameBackgroundHeight.toPx().coerceAtMost(bottom)
                                val extension = UiSpacing.dayNameBackgroundExtension.toPx()
                                val corner = UiSpacing.dayNameBackgroundCorner.toPx()
                                val stripe = Path().apply {
                                    addSquircleRect(size.width + extension * 2, height, corner, corner, corner, corner)
                                }
                                onDrawBehind {
                                    translate(left = -extension, top = bottom - height) { drawPath(stripe, nameBackground) }
                                }
                            }
                        else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = event.name,
                        modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
                        style = textStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(if (difference < 0) R.string.day_elapsed else R.string.day_remaining),
                        modifier = Modifier.padding(start = UiSpacing.compactGap).alignByBaseline(),
                        style = textStyle,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            DayCount(count, countLayout)
        }
    }
}

internal data class DayCountLayout(val style: TextStyle, val width: Dp)

@Composable
internal fun rememberDayCountLayout(): DayCountLayout {
    val textStyle = MiuixTheme.textStyles.main
    val numberStyle = remember(textStyle) {
        textStyle.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
        )
    }
    val textMeasurer = rememberTextMeasurer(cacheSize = 1)
    val density = LocalDensity.current
    return remember(textMeasurer, numberStyle, density) {
        val width = textMeasurer.measure("00000", style = numberStyle, maxLines = 1).size.width
        DayCountLayout(numberStyle, with(density) { width.toDp() })
    }
}

@Composable
private fun DayCount(count: Long, layout: DayCountLayout) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = count.toString(),
            modifier = Modifier.width(layout.width),
            style = layout.style,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = stringResource(R.string.day_unit),
            modifier = Modifier.padding(start = UiSpacing.compactGap),
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            softWrap = false,
        )
    }
}
