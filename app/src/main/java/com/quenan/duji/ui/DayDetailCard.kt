package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import java.time.Period
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.drawGlassShadow
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

@Composable
internal fun DayDetailCard(
    event: DayEvent, occurrenceEpochDay: Long, environment: DayEnvironment, clockRunning: Boolean = true,
    wallpaperBackdrop: Backdrop? = null,
) {
    val color = StatusColors.eventColor(event.draft.color)
    val textColor = when (event.appearance.cardTextColor) {
        1 -> Color.White
        2 -> Color.Black
        else -> null
    }
    val glassBackdrop = wallpaperBackdrop.takeIf { event.appearance.glass && isRuntimeShaderSupported() }
    DayDetailCardContent(event, occurrenceEpochDay, environment, clockRunning, glassBackdrop, color, textColor)
}

@Composable
private fun DayDetailCardContent(
    event: DayEvent, occurrenceEpochDay: Long, environment: DayEnvironment, clockRunning: Boolean,
    wallpaperBackdrop: Backdrop?, color: Color, textColor: Color?,
) {
    val draft = event.draft
    val date = remember(occurrenceEpochDay) { LocalDate.ofEpochDay(occurrenceEpochDay) }
    val target = remember(date, environment.zone) {
        date.atStartOfDay(environment.zone).toInstant()
    }
    val clock = rememberDayDetailClock(draft.preciseTime && clockRunning, target)
    val elapsed by remember(clock, target, draft.preciseTime, environment.today, date) {
        computedStateOf {
            if (draft.preciseTime) clock.value >= target else date < environment.today
        }
    }
    val glass = wallpaperBackdrop != null
    val transparentGlass = glass && color.alpha == 0f
    val titleBackground = if (glass) color.copy(alpha = color.alpha * event.appearance.glassTint) else color
    val titleColor = textColor ?: StatusColors.eventTitleColor(titleBackground, MiuixTheme.colorScheme.surfaceContainer)
    val bodyBackground = if (glass) Color.Transparent else color.copy(alpha = color.alpha * event.appearance.cardTint)
        .compositeOver(MiuixTheme.colorScheme.surfaceContainer)
    val titleShadow = StatusColors.eventTitleShadow(color)
    val footerBackground = if (transparentGlass) Color.Transparent else
        MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (glass) 0.1f else 1f)
    Box(
        Modifier.fillMaxWidth().padding(horizontal = UiSpacing.section).offset(y = -UiSpacing.section),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.widthIn(max = UiSpacing.dayDetailMaxWidth).fillMaxWidth().aspectRatio(1f)
                .then(if (glass) Modifier else Modifier.drawWithCache {
                    val shape = GlassShape(UiSpacing.dayDetailCorner)
                    val shadow = GlassShadow(StatusColors.dayCardShadow, 0f, 12f, 48f, 0.5f)
                    onDrawBehind { drawGlassShadow(shape, shadow, 1f) }
                })
                .dayCardGlass(wallpaperBackdrop, event.appearance, color),
            cornerRadius = UiSpacing.dayDetailCorner,
            insideMargin = PaddingValues(),
            colors = CardDefaults.defaultColors(color = if (glass) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer),
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.2f).zIndex(1f)
                        .then(if (glass) Modifier else Modifier.drawWithCache {
                            val shape = GlassShape(UiSpacing.dayDetailCorner, UiSpacing.dayDetailCorner, 0.dp, 0.dp)
                            val shadow = GlassShadow(titleShadow, 0f, 9f, 24f, 0.5f)
                            onDrawBehind { drawGlassShadow(shape, shadow, 1f) }
                        })
                        .background(titleBackground)
                        .padding(horizontal = UiSpacing.cardContent, vertical = UiSpacing.inlineGap),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (elapsed) R.string.day_detail_elapsed else R.string.day_detail_remaining, draft.name,
                        ),
                        style = dayCardTextStyle(MiuixTheme.textStyles.title2, titleColor),
                        color = titleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.65f)
                        .background(bodyBackground).padding(UiSpacing.cardContent),
                    contentAlignment = Alignment.Center,
                ) {
                    DayDetailNumbers(event, date, environment, clock, target, bodyBackground, textColor)
                }
                val weekdays = stringArrayResource(R.array.weekday_names)
                val dateLabel = dayDateLabel(date.toEpochDay(), draft.isLunar, draft.hideYear)
                val footerColor = textColor ?: MiuixTheme.colorScheme.onSurfaceVariantSummary
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.15f)
                        .background(footerBackground).padding(UiSpacing.inlineGap),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.day_detail_date, dateLabel, weekdays[date.dayOfWeek.value - 1]),
                        style = dayCardTextStyle(MiuixTheme.textStyles.body2, footerColor),
                        color = footerColor,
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
    backgroundColor: Color,
    textColor: Color?,
) {
    val duration = if (event.draft.preciseTime) Duration.between(clock.value, target).abs() else Duration.ZERO
    val days = (if (event.draft.preciseTime) duration.toDays()
        else abs(date.toEpochDay() - environment.today.toEpochDay())) + if (event.draft.includeStartDay) 1 else 0
    var calendarFormat by rememberSaveable(event.id) { mutableStateOf(false) }
    val grouped = calendarFormat && days >= 7
    val numberColor = textColor ?: MiuixTheme.colorScheme.onSurface
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = UiSpacing.inlineGap,
            colors = CardDefaults.defaultColors(color = backgroundColor),
            showIndication = true,
            onClick = if (days >= 7) ({ calendarFormat = !calendarFormat }) else null,
        ) {
            Text(
                text = if (grouped) dayDetailPeriodLabel(days, date, environment.today) else AnnotatedString(days.toString()),
                autoSize = TextAutoSize.StepBased(
                    minFontSize = if (grouped) 20.sp else 32.sp,
                    maxFontSize = if (grouped) 48.sp else 96.sp,
                    stepSize = 2.sp,
                ),
                fontWeight = FontWeight.Bold,
                style = dayCardTextStyle(MiuixTheme.textStyles.main, numberColor),
                color = numberColor,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        if (event.draft.preciseTime) {
            val timeColor = textColor ?: MiuixTheme.colorScheme.onSurfaceVariantSummary
            val timeStyle = dayCardTextStyle(MiuixTheme.textStyles.body1, timeColor).copy(
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
            )
            Row(
                modifier = Modifier.padding(top = UiSpacing.inlineGap),
                horizontalArrangement = Arrangement.spacedBy(UiSpacing.inlineGap),
            ) {
                listOf(
                    stringResource(R.string.day_detail_days, days),
                    stringResource(R.string.day_detail_hours, duration.toHours() % 24),
                    stringResource(R.string.day_detail_minutes, duration.toMinutes() % 60),
                    stringResource(R.string.day_detail_seconds, duration.seconds % 60),
                ).forEach { part ->
                    Text(
                        text = part,
                        style = timeStyle,
                        color = timeColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun dayCardTextStyle(base: TextStyle, color: Color): TextStyle {
    val density = LocalDensity.current.density
    return remember(base, color, density) {
        base.copy(shadow = Shadow(StatusColors.dayCardTextShadow(color), Offset(0f, density), 2f * density))
    }
}

@Composable
private fun dayDetailPeriodLabel(days: Long, date: LocalDate, today: LocalDate): AnnotatedString {
    val period = remember(days, date, today) {
        val start = if (date < today) date else date.minusDays(days)
        Period.between(start, start.plusDays(days))
    }
    val label = when {
        period.years > 0 -> stringResource(R.string.day_detail_years_months_days, period.years, period.months, period.days)
        period.months > 0 -> stringResource(R.string.day_detail_months_days, period.months, period.days)
        else -> stringResource(R.string.day_detail_weeks_days, days / 7, days % 7)
    }
    return remember(label) {
        buildAnnotatedString {
            append(label)
            val unitStyle = SpanStyle(fontSize = 0.65.em, fontWeight = FontWeight.Medium)
            label.forEachIndexed { index, character ->
                if (character.isLetter()) addStyle(unitStyle, index, index + 1)
            }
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
