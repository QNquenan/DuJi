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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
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
import androidx.compose.ui.text.withStyle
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
import com.quenan.duji.data.day.DayAppearanceEffects
import com.quenan.duji.data.day.DayListItem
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
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.drawGlassShadow
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlin.math.abs

@Composable
internal fun DayDetailCard(
    event: DayEvent, occurrenceEpochDay: Long, environment: DayEnvironment, unit: DayDetailUnit,
    clockRunning: Boolean = true,
    wallpaperBackdrop: Backdrop? = null,
) {
    val color = StatusColors.eventColor(event.draft.color)
    val textColor = when (event.appearance.cardTextColor) {
        1 -> Color.White
        2 -> Color.Black
        else -> null
    }
    val glassBackdrop = wallpaperBackdrop.takeIf { event.appearance.glass && isRuntimeShaderSupported() }
    key(glassBackdrop != null) {
        DayDetailCardContent(event, occurrenceEpochDay, environment, clockRunning, glassBackdrop, color, textColor, unit)
    }
}

@Composable
private fun DayDetailCardContent(
    event: DayEvent, occurrenceEpochDay: Long, environment: DayEnvironment, clockRunning: Boolean,
    wallpaperBackdrop: Backdrop?, color: Color, textColor: Color?,
    unit: DayDetailUnit,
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
    DayCalendarCard(
        name = draft.name, date = date, isLunar = draft.isLunar, hideYear = draft.hideYear,
        elapsed = elapsed, color = color, appearance = event.appearance, textColor = textColor,
        wallpaperBackdrop = wallpaperBackdrop,
    ) { bodyBackground ->
        DayDetailNumbers(event, date, environment, clock, target, bodyBackground, textColor, unit)
    }
}

@Composable
internal fun DayCalendarTile(
    event: DayListItem,
    environment: DayEnvironment,
    modifier: Modifier = Modifier,
    onOpenDay: (Long) -> Unit,
    onLongPressDay: (DayListItem, Rect) -> Unit,
) {
    var bounds by remember(event.id) { mutableStateOf(Rect.Zero) }
    val date = remember(event.nextOccurrenceEpochDay) { LocalDate.ofEpochDay(event.nextOccurrenceEpochDay) }
    val difference = event.nextOccurrenceEpochDay - environment.today.toEpochDay()
    val days = abs(difference) + if (event.includeStartDay) 1 else 0
    DayCalendarCard(
        name = event.name, date = date, isLunar = event.isLunar, hideYear = event.hideYear,
        elapsed = difference < 0, color = StatusColors.eventColor(event.color),
        appearance = DayAppearanceEffects(), textColor = null,
        compact = true,
        modifier = modifier.dayItemMenuSource(event.id).onGloballyPositioned { bounds = it.boundsInWindow() },
        onClick = { onOpenDay(event.id) },
        onLongPress = { onLongPressDay(event, bounds) },
    ) { bodyBackground ->
        DayCalendarNumber(days, DayDetailUnit.DAYS, bodyBackground, textColor = null, compact = true)
    }
}

@Composable
private fun DayCalendarCard(
    name: String, date: LocalDate, isLunar: Boolean, hideYear: Boolean, elapsed: Boolean,
    color: Color, appearance: DayAppearanceEffects, textColor: Color?,
    wallpaperBackdrop: Backdrop? = null, compact: Boolean = false,
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    numbers: @Composable (Color) -> Unit,
) {
    val glass = wallpaperBackdrop != null
    val transparentGlass = glass && color.alpha == 0f
    val bodyBackground = if (glass) Color.Transparent else color.copy(alpha = color.alpha * appearance.cardTint)
        .compositeOver(MiuixTheme.colorScheme.surfaceContainer)
    val titleBackground = when {
        color.alpha == 0f -> bodyBackground
        glass -> color.copy(alpha = color.alpha * appearance.glassTint)
        else -> color
    }
    val titleColor = textColor ?: StatusColors.eventTitleColor(titleBackground, MiuixTheme.colorScheme.surfaceContainer)
    val titleShadow = if (color.alpha > 0f) StatusColors.eventTitleShadow(color) else Color.Transparent
    val footerBackground = if (transparentGlass) Color.Transparent else
        MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (glass) 0.1f else 1f)
    val corner = if (compact) UiSpacing.dayCalendarCorner else UiSpacing.dayDetailCorner
    Box(
        modifier.then(if (compact) Modifier else
            Modifier.fillMaxWidth().padding(horizontal = UiSpacing.section).offset(y = -UiSpacing.section)),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.then(if (compact) Modifier else Modifier.widthIn(max = UiSpacing.dayDetailMaxWidth))
                .fillMaxWidth().aspectRatio(1f)
                .then(if (glass) Modifier else Modifier.drawWithCache {
                    val shape = GlassShape(corner)
                    val shadow = GlassShadow(StatusColors.dayCardShadow, 0f, if (compact) 6f else 12f, if (compact) 24f else 48f, 0.5f)
                    onDrawBehind { drawGlassShadow(shape, shadow, 1f) }
                })
                .dayCardGlass(wallpaperBackdrop, appearance, color),
            cornerRadius = corner,
            pressFeedbackType = if (onClick != null) PressFeedbackType.Sink else PressFeedbackType.None,
            onClick = onClick,
            onLongPress = onLongPress,
            insideMargin = PaddingValues(),
            colors = CardDefaults.defaultColors(color = if (glass) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer),
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.2f).zIndex(1f)
                        .then(if (glass) Modifier else Modifier.drawWithCache {
                            val shape = GlassShape(corner, corner, 0.dp, 0.dp)
                            val shadow = GlassShadow(titleShadow, 0f, if (compact) 4.5f else 9f, if (compact) 12f else 24f, 0.5f)
                            onDrawBehind { drawGlassShadow(shape, shadow, 1f) }
                        })
                        .background(titleBackground)
                        .padding(
                            horizontal = if (compact) UiSpacing.inlineGap else UiSpacing.cardContent,
                            vertical = if (compact) UiSpacing.compactGap else UiSpacing.inlineGap,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (elapsed) R.string.day_detail_elapsed else R.string.day_detail_remaining, name,
                        ),
                        style = dayCardTextStyle(MiuixTheme.textStyles.title2, titleColor),
                        autoSize = if (compact) TextAutoSize.StepBased(10.sp, 16.sp, 1.sp) else null,
                        color = titleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.65f)
                        .background(bodyBackground).padding(if (compact) UiSpacing.inlineGap else UiSpacing.cardContent),
                    contentAlignment = Alignment.Center,
                ) {
                    numbers(bodyBackground)
                }
                val weekdays = stringArrayResource(R.array.weekday_names)
                val dateLabel = dayDateLabel(date.toEpochDay(), isLunar, hideYear)
                val footerColor = textColor ?: MiuixTheme.colorScheme.onSurfaceVariantSummary
                Box(
                    modifier = Modifier.fillMaxWidth().weight(0.15f)
                        .background(footerBackground).padding(if (compact) UiSpacing.compactGap else UiSpacing.inlineGap),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.day_detail_date, dateLabel, weekdays[date.dayOfWeek.value - 1]),
                        style = dayCardTextStyle(MiuixTheme.textStyles.body2, footerColor),
                        autoSize = if (compact) TextAutoSize.StepBased(8.sp, 11.sp, 1.sp) else null,
                        maxLines = if (compact) 1 else Int.MAX_VALUE,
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
    unit: DayDetailUnit,
) {
    val duration = if (event.draft.preciseTime) Duration.between(clock.value, target).abs() else Duration.ZERO
    val days = (if (event.draft.preciseTime) duration.toDays()
        else abs(date.toEpochDay() - environment.today.toEpochDay())) + if (event.draft.includeStartDay) 1 else 0
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DayCalendarNumber(days, unit, backgroundColor, textColor)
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
private fun DayCalendarNumber(
    days: Long, unit: DayDetailUnit, backgroundColor: Color, textColor: Color?, compact: Boolean = false,
) {
    val converted = unit != DayDetailUnit.DAYS
    val numberColor = textColor ?: MiuixTheme.colorScheme.onSurface
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = UiSpacing.inlineGap,
        colors = CardDefaults.defaultColors(color = backgroundColor),
    ) {
        Text(
            text = dayDetailNumberLabel(days, unit),
            autoSize = TextAutoSize.StepBased(
                minFontSize = if (compact) 20.sp else if (converted) 20.sp else 32.sp,
                maxFontSize = if (compact) 52.sp else if (converted) 80.sp else 96.sp,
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
}

@Composable
private fun dayCardTextStyle(base: TextStyle, color: Color): TextStyle {
    val density = LocalDensity.current.density
    return remember(base, color, density) {
        base.copy(shadow = Shadow(StatusColors.dayCardTextShadow(color), Offset(0f, density), 2f * density))
    }
}

@Composable
private fun dayDetailNumberLabel(days: Long, unit: DayDetailUnit): AnnotatedString {
    val parts = remember(days, unit) { unit.parts(days) }
    val labels = parts.map { stringResource(it.unit.label) }
    return remember(parts, labels, unit) {
        buildAnnotatedString {
            parts.forEachIndexed { index, part ->
                if (index > 0) append('\u2002')
                append(part.number)
                if (unit != DayDetailUnit.DAYS) {
                    append('\u2009')
                    withStyle(SpanStyle(fontSize = 0.45.em, fontWeight = FontWeight.Medium)) {
                        append(labels[index])
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberDayDetailClock(precise: Boolean, target: Instant): State<Instant> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val ticking = precise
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
