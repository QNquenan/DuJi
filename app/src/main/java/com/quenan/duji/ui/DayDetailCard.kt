package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayEvent
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

@Composable
internal fun DayDetailCard(event: DayEvent, occurrenceEpochDay: Long, environment: DayEnvironment) {
    val draft = event.draft
    val date = remember(occurrenceEpochDay) { LocalDate.ofEpochDay(occurrenceEpochDay) }
    val target = remember(date, draft.reminderMinutes, environment.zone) {
        date.atTime(draft.reminderMinutes / 60, draft.reminderMinutes % 60)
            .atZone(environment.zone).toInstant()
    }
    val clock = rememberDayDetailClock(draft.preciseTime, target)
    val elapsed by remember(clock, target, draft.preciseTime, environment.today, date) {
        computedStateOf {
            if (draft.preciseTime) clock.value >= target else date < environment.today
        }
    }
    val color = StatusColors.eventColor(draft.color)
    Box(Modifier.fillMaxWidth().padding(horizontal = UiSpacing.section), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.widthIn(max = UiSpacing.dayDetailMaxWidth).fillMaxWidth().aspectRatio(0.8f),
            cornerRadius = UiSpacing.dayDetailCorner,
            insideMargin = PaddingValues(),
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.25f)
                        .background(color).padding(UiSpacing.cardContent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (elapsed) R.string.day_detail_elapsed else R.string.day_detail_remaining, draft.name,
                        ),
                        style = MiuixTheme.textStyles.title2,
                        color = MiuixTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.6f)
                        .background(MiuixTheme.colorScheme.surfaceContainer).padding(UiSpacing.cardContent),
                    contentAlignment = Alignment.Center,
                ) {
                    DayDetailNumbers(event, date, environment, clock, target)
                }
                val weekdays = stringArrayResource(R.array.weekday_names)
                val dateLabel = dayDateLabel(date.toEpochDay(), draft.isLunar, draft.hideYear)
                val timeLabel = if (draft.preciseTime) {
                    stringResource(R.string.day_detail_time, draft.reminderMinutes / 60, draft.reminderMinutes % 60)
                } else ""
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.15f)
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh).padding(UiSpacing.inlineGap),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.day_detail_date, dateLabel, timeLabel, weekdays[date.dayOfWeek.value - 1]),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayDetailNumbers(
    event: DayEvent,
    date: LocalDate,
    environment: DayEnvironment,
    clock: State<Instant>,
    target: Instant,
) {
    val duration = if (event.draft.preciseTime) Duration.between(clock.value, target).abs() else Duration.ZERO
    val days = (if (event.draft.preciseTime) duration.toDays()
        else abs(date.toEpochDay() - environment.today.toEpochDay())) + if (event.draft.includeStartDay) 1 else 0
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.day_count, days),
            autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 96.sp, stepSize = 2.sp),
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        if (event.draft.preciseTime) {
            Text(
                text = stringResource(
                    R.string.day_detail_precise_time,
                    duration.toHours() % 24, duration.toMinutes() % 60, duration.seconds % 60,
                ),
                modifier = Modifier.padding(top = UiSpacing.inlineGap),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun rememberDayDetailClock(precise: Boolean, target: Instant): State<Instant> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val ticking = precise && !LocalNavTransitionScope.current.isRunning
    return produceState(Instant.now(), ticking, target, lifecycle) {
        if (ticking) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (isActive) {
                    value = Instant.now()
                    delay(1_000 - value.toEpochMilli() % 1_000)
                }
            }
        }
    }
}
