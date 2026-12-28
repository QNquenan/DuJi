package com.quenan.duji.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.pomodoro.PomodoroFocusDay
import com.quenan.duji.data.pomodoro.PomodoroStatsRepository
import com.quenan.duji.ui.theme.UiSpacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PlainTooltip
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipAnchorPosition
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.basic.TooltipDefaults
import top.yukonga.miuix.kmp.basic.TooltipScope
import top.yukonga.miuix.kmp.basic.rememberTooltipState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Activity
import top.yukonga.miuix.kmp.icon.symbol.DigitalStatistics
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.squircle.squircleBackground

private const val WeekDays = 7
private const val MonthDays = 30

private data class FocusStatsDay(
    val date: LocalDate,
    val minutes: Int,
    val rounds: Int,
)

@Composable
internal fun FocusStatsPage(repository: PomodoroStatsRepository, onBack: () -> Unit) {
    val history by repository.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val today = remember { LocalDate.now() }
    var rangeDays by rememberSaveable { mutableIntStateOf(WeekDays) }
    val days = remember(history, today, rangeDays) { historyWindow(history, today, rangeDays) }
    val totalMinutes = remember(days) { days.sumOf { it.minutes } }
    val totalRounds = remember(days) { days.sumOf { it.rounds } }
    val activeDays = remember(days) { days.count { it.minutes > 0 } }
    val streak = remember(history, today) { currentStreak(history, today) }
    val backdrop = rememberBlurBackdrop()
    val tabBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val rangeLabels = listOf(
        stringResource(R.string.pomodoro_focus_stats_week),
        stringResource(R.string.pomodoro_focus_stats_month),
    )

    PageScaffold(
        title = stringResource(R.string.pomodoro_focus_stats),
        navigationIcon = { BackNavigationIcon(onBack) },
        backdrop = backdrop,
        backgroundContent = {
            val accent = MiuixTheme.colorScheme.primary
            Box(
                Modifier.fillMaxSize()
                    .layerBackdrop(tabBackdrop)
                    .drawWithCache {
                        val wash = Brush.radialGradient(
                            listOf(
                                accent.copy(alpha = 0.07f),
                                accent.copy(alpha = 0f),
                            ),
                        )
                        onDrawBehind { drawRect(wash) }
                    },
            )
        },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        item {
            GlassSegmentedTabRow(
                tabs = rangeLabels,
                selectedIndex = if (rangeDays == WeekDays) 0 else 1,
                onSelect = { rangeDays = if (it == 0) WeekDays else MonthDays },
                backdrop = tabBackdrop,
                modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal),
                selectedContentColor = MiuixTheme.colorScheme.primary,
                contentColor = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        item {
            FocusStatsHero(totalMinutes, totalRounds, Modifier.focusStatsItemPadding())
        }
        item {
            Row(Modifier.focusStatsItemPadding(), horizontalArrangement = Arrangement.spacedBy(UiSpacing.cardGap)) {
                FocusStatsMetric(
                    modifier = Modifier.weight(1f),
                    icon = MiuixIcons.Symbol.Activity,
                    label = stringResource(R.string.pomodoro_focus_stats_active_days),
                    value = pluralStringResource(R.plurals.pomodoro_focus_stats_days, activeDays, activeDays),
                )
                FocusStatsMetric(
                    modifier = Modifier.weight(1f),
                    icon = MiuixIcons.Symbol.DigitalStatistics,
                    label = stringResource(R.string.pomodoro_focus_stats_streak),
                    value = pluralStringResource(R.plurals.pomodoro_focus_stats_days, streak, streak),
                )
            }
        }
        item {
            FocusStatsChart(
                days = days,
                periodLabel = if (rangeDays == WeekDays) rangeLabels[0] else rangeLabels[1],
                modifier = Modifier.focusStatsItemPadding(),
            )
        }
    }
}

@Composable
private fun FocusStatsHero(totalMinutes: Int, totalRounds: Int, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    GlassCard(
        modifier = modifier,
        insideMargin = PaddingValues(UiSpacing.cardContent),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.pomodoro_focus_stats_time),
                    color = colors.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                )
                Text(
                    text = focusDuration(totalMinutes),
                    modifier = Modifier.padding(top = UiSpacing.inlineGap),
                    color = colors.onSurface,
                    style = MiuixTheme.textStyles.title1.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.pomodoro_rounds,
                        totalRounds,
                        totalRounds,
                    ),
                    modifier = Modifier.padding(top = UiSpacing.compactGap),
                    color = colors.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                )
            }
            Box(
                modifier = Modifier.size(56.dp)
                    .squircleBackground(colors.primary.copy(alpha = 0.13f), 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIcons.Symbol.Timer.toImageVector(),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
private fun FocusStatsMetric(
    modifier: Modifier,
    icon: top.yukonga.miuix.kmp.symbol.VariableSymbol,
    label: String,
    value: String,
) {
    val colors = MiuixTheme.colorScheme
    GlassCard(
        modifier = modifier,
        insideMargin = PaddingValues(UiSpacing.cardContent),
    ) {
        Icon(
            imageVector = icon.toImageVector(),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            modifier = Modifier.padding(top = UiSpacing.inlineGap),
            color = colors.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2,
        )
        Text(
            text = value,
            modifier = Modifier.padding(top = UiSpacing.compactGap),
            color = colors.onSurface,
            style = MiuixTheme.textStyles.title4.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun FocusStatsChart(days: List<FocusStatsDay>, periodLabel: String, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    GlassCard(
        modifier = modifier,
        insideMargin = PaddingValues(UiSpacing.cardContent),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = MiuixIcons.Symbol.Activity.toImageVector(),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.pomodoro_focus_stats_chart_title),
                modifier = Modifier.padding(start = UiSpacing.inlineGap),
                color = colors.onSurface,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = periodLabel,
                color = colors.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.body2,
            )
        }
        Spacer(Modifier.height(UiSpacing.itemGap))
        if (days.any { it.minutes > 0 }) {
            key(days.size) { FocusBars(days) }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = UiSpacing.section),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = MiuixIcons.Symbol.DigitalStatistics.toImageVector(),
                    contentDescription = null,
                    tint = colors.onSurfaceVariantSummary,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = stringResource(R.string.pomodoro_focus_stats_empty),
                    modifier = Modifier.padding(top = UiSpacing.inlineGap),
                    color = colors.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun FocusBars(days: List<FocusStatsDay>) {
    val colors = MiuixTheme.colorScheme
    val maxMinutes = days.maxOf { it.minutes }.coerceAtLeast(1)
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale, days.size) {
        DateTimeFormatter.ofPattern(if (days.size <= WeekDays) "E" else "d", locale)
    }
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    }
    val chartHeight = 148.dp
    Column {
        Row(Modifier.fillMaxWidth().height(chartHeight)) {
            days.forEach { day ->
                val height = if (day.minutes == 0) 4.dp else {
                    ((chartHeight - 10.dp) * (day.minutes.toFloat() / maxMinutes)).coerceAtLeast(1.dp)
                }
                FocusBar(day, height, dateFormatter)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEachIndexed { index, day ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val showLabel = days.size <= WeekDays || index == 0 || index == days.lastIndex || index % 5 == 0
                    if (showLabel) {
                        Text(
                            text = day.date.format(formatter),
                            color = colors.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.body2,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.FocusBar(day: FocusStatsDay, height: Dp, dateFormatter: DateTimeFormatter) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val tooltip = rememberTooltipState(isPersistent = true)
    val active = tooltip.transition.targetState
    val date = remember(day.date, dateFormatter) { day.date.format(dateFormatter) }
    val rounds = pluralStringResource(R.plurals.pomodoro_rounds, day.rounds, day.rounds)
    val details = "$date\n${focusDuration(day.minutes)} · $rounds"
    val fill = when {
        active -> colors.primary
        day.minutes == 0 -> colors.onSurface.copy(alpha = 0.08f)
        else -> colors.primary.copy(alpha = 0.88f)
    }
    Box(
        modifier = Modifier.weight(1f).fillMaxHeight()
            .semantics {
                contentDescription = details
                selected = active
            }
            .clickable(interactionSource = null, indication = null, role = Role.Button) {
                if (tooltip.isVisible) tooltip.dismiss() else scope.launch { tooltip.show() }
            }
            .padding(bottom = 2.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val bar = Modifier.fillMaxWidth(0.54f).height(height).squircleBackground(fill, height / 2)
        if (tooltip.isVisible) {
            PageBackHandler(enabled = active, onBack = tooltip::dismiss)
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { FocusBarTooltip(details) },
                state = tooltip,
                enableUserInput = false,
                modifier = bar,
            ) {}
        } else {
            Spacer(bar)
        }
    }
}

@Composable
private fun TooltipScope.FocusBarTooltip(details: String) {
    val caretSize = TooltipDefaults.caretSize
    val inset = with(LocalDensity.current) {
        (TooltipDefaults.PlainTooltipCornerRadius + caretSize.width / 2).toPx()
    }
    var caretCenter by remember { mutableFloatStateOf(0f) }
    Box(
        Modifier.onGloballyPositioned { coordinates ->
            val width = coordinates.size.width
            // 柱子和弹窗分属不同窗口，按屏幕坐标换算到弹窗根节点，避开入场缩放。
            val bar = obtainAnchorBounds()
            caretCenter = if (bar != null && bar.isAttached) {
                val center = bar.localToScreen(Offset(bar.size.width / 2f, 0f))
                val x = coordinates.findRootCoordinates().screenToLocal(center).x
                if (x in inset..(width - inset)) x else width / 2f
            } else {
                width / 2f
            }
        },
    ) {
        PlainTooltip(modifier = Modifier.padding(bottom = caretSize.height)) {
            Text(
                text = details,
                style = MiuixTheme.textStyles.body2,
                color = TooltipDefaults.plainTooltipContentColor,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(
            Modifier.align(AbsoluteAlignment.BottomLeft)
                .size(caretSize)
                .graphicsLayer {
                    translationX = caretCenter - size.width / 2f
                    scaleY = -1f
                }
                .background(TooltipDefaults.plainTooltipContainerColor, TooltipDefaults.caretShape()),
        )
    }
}

private fun Modifier.focusStatsItemPadding(): Modifier =
    padding(horizontal = UiSpacing.pageHorizontal).padding(bottom = UiSpacing.cardGap)

@Composable
private fun focusDuration(minutes: Int): String = if (minutes >= 60) {
    stringResource(R.string.pomodoro_focus_duration_hours, minutes / 60, minutes % 60)
} else {
    stringResource(R.string.pomodoro_focus_duration_minutes, minutes)
}

private fun historyWindow(
    history: List<PomodoroFocusDay>,
    today: LocalDate,
    days: Int,
): List<FocusStatsDay> {
    val values = history.associateBy { it.epochDay }
    return (days - 1 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val value = values[date.toEpochDay()]
        FocusStatsDay(date, value?.minutes ?: 0, value?.rounds ?: 0)
    }
}

private fun currentStreak(history: List<PomodoroFocusDay>, today: LocalDate): Int {
    val values = history.associateBy { it.epochDay }
    var date = if ((values[today.toEpochDay()]?.minutes ?: 0) > 0) today else today.minusDays(1)
    var streak = 0
    while ((values[date.toEpochDay()]?.minutes ?: 0) > 0) {
        streak++
        date = date.minusDays(1)
    }
    return streak
}
