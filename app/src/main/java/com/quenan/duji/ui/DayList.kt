package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.quenan.duji.R
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DaySummary
import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.dayList(
    days: LazyPagingItems<DaySummary>,
    environment: DayEnvironment,
    scheduleError: Boolean,
    active: Boolean,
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
        emptyStateCard(
            if (days.loadState.refresh is LoadState.Loading) R.string.loading_days else R.string.those_days_empty,
        )
    } else if (days.itemCount > 0) {
        item(key = "day_top_space") { Spacer(Modifier.height(12.dp)) }
    }
    items(count = days.itemCount, key = days.itemKey { it.event.id }, contentType = { "day" }) { index ->
        days[index]?.let { DayEventCard(it, environment, active) }
    }
    when (days.loadState.append) {
        is LoadState.Error -> item(key = "day_append_error") { DayReadError(days::retry) }
        is LoadState.Loading -> item(key = "day_loading_more") {
            Text(
                stringResource(R.string.loading_days),
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        else -> Unit
    }
}

@Composable
private fun DayReadError(onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
        insideMargin = PaddingValues(16.dp),
    ) {
        Text(stringResource(R.string.day_read_failed))
        TextButton(text = stringResource(R.string.retry), onClick = onRetry)
    }
}

@Composable
private fun DayEventCard(summary: DaySummary, environment: DayEnvironment, active: Boolean) {
    val event = summary.event
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
        insideMargin = PaddingValues(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            event.emoji?.let { Text(it, fontSize = 28.sp, modifier = Modifier.padding(end = 12.dp)) }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        event.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MiuixTheme.textStyles.main,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    event.color?.let {
                        Box(
                            Modifier.padding(start = 8.dp).size(width = 24.dp, height = 16.dp)
                                .squircleBackground(Color(it), 4.dp),
                        )
                    }
                }
                Text(
                    text = daySummaryDate(summary),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 6.dp),
                )
                if (event.pinned) {
                    Text(
                        stringResource(R.string.pin_event),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            DayCountdown(summary, environment, active)
        }
    }
}

@Composable
private fun daySummaryDate(summary: DaySummary): String {
    val lunar = summary.lunarDate
    val hideYear = summary.event.hideYear
    if (lunar != null) {
        val monthNames = stringArrayResource(R.array.lunar_month_names)
        val dayNames = stringArrayResource(R.array.lunar_day_names)
        val name = monthNames[lunar.month - 1]
        val month = if (lunar.leap) stringResource(R.string.leap_month, name) else name
        return if (hideYear) stringResource(R.string.lunar_month_day, month, dayNames[lunar.day - 1])
        else stringResource(R.string.lunar_full_date, lunar.year, month, dayNames[lunar.day - 1])
    }
    val date = summary.date
    return if (hideYear) stringResource(R.string.solar_month_day, date.monthValue, date.dayOfMonth)
    else stringResource(R.string.solar_full_date, date.year, date.monthValue, date.dayOfMonth)
}

@Composable
private fun DayCountdown(summary: DaySummary, environment: DayEnvironment, active: Boolean) {
    val event = summary.event
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(
        initialValue = Instant.now(), key1 = event.preciseTime, key2 = active, key3 = lifecycle,
    ) {
        if (event.preciseTime && active) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    value = Instant.now()
                    delay(1_000 - System.currentTimeMillis() % 1_000)
                }
            }
        }
    }
    val target = remember(summary.date, environment.zone) { summary.date.atStartOfDay(environment.zone).toInstant() }
    val difference = event.nextOccurrenceEpochDay - environment.today.toEpochDay()
    val elapsed = if (event.preciseTime) now > target else difference < 0
    Column(
        modifier = Modifier.padding(start = 16.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            stringResource(if (difference == 0L && !event.preciseTime) R.string.day_today
                else if (elapsed) R.string.day_elapsed else R.string.day_remaining),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        if (event.preciseTime) {
            val seconds = abs(Duration.between(now, target).seconds) + if (event.includeStartDay) 86_400 else 0
            Text(
                stringResource(R.string.day_precise_count, seconds / 86_400,
                    seconds / 3_600 % 24, seconds / 60 % 60, seconds % 60),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.primary,
            )
        } else {
            val days = abs(difference) + if (event.includeStartDay) 1 else 0
            Text(
                stringResource(R.string.day_count, days),
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.primary,
            )
        }
    }
}
