package com.quenan.duji.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import com.quenan.duji.widget.WidgetContent
import com.quenan.duji.widget.WidgetDay
import com.quenan.duji.widget.WidgetPreview
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.drawGlassEdge
import top.yukonga.miuix.kmp.material.drawGlassShadow
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun WidgetSample(preview: WidgetPreview) {
    val content = when (preview) {
        WidgetPreview.Calendar, WidgetPreview.MiniCalendar, WidgetPreview.DayList -> WidgetContent.Days(listOf(
            WidgetDay(0, stringResource(R.string.widget_trip), 12, 6, 21),
            WidgetDay(0, stringResource(R.string.widget_birthday), 18, 6, 27),
            WidgetDay(0, stringResource(R.string.widget_festival), 28, 7, 7),
        ))
        WidgetPreview.CheckIn, WidgetPreview.CheckInDetail -> WidgetContent.CheckIn(
            0, stringResource(R.string.widget_read), true, 16, 9, 128,
        )
        WidgetPreview.Profile -> WidgetContent.Profile(
            0, stringResource(R.string.widget_name), stringResource(R.string.widget_friend), null,
        )
        WidgetPreview.Pomodoro -> WidgetContent.Pomodoro(LocalAppSettings.current.pomodoro)
    }
    WidgetSample(preview, content, null)
}

@Composable
internal fun WidgetSample(
    preview: WidgetPreview,
    content: WidgetContent?,
    avatarStore: PersonAvatarStore?,
) {
    val corner = if (preview.rows == 1) UiSpacing.widgetSmallCorner else UiSpacing.widgetCorner
    val colors = MiuixTheme.colorScheme
    val surface = colors.surfaceContainer.copy(alpha = 1f)
    val dark = surface.luminance() < 0.5f
    // 加法高光在纯白上会饱和，着色器和描边需使用相同的略暗底色。
    val edgeBase = StatusColors.dayCardShadow.compositeOver(surface)
    GlassCard(
        modifier = Modifier.size(preview.width, preview.height)
            .drawWithCache {
                val shape = GlassShape(corner)
                val shadow = GlassShadow(StatusColors.dayCardShadow, 0f, 6f, 24f, 0.5f)
                val stroke = if (dark) GlassEdgeStrokes.MiddleDark else GlassEdgeStrokes.MiddleLight.run {
                    copy(color = color.copy(alpha = 0.02f))
                }
                val style = GlassDefaults.style(dark)
                onDrawWithContent {
                    drawGlassShadow(shape, shadow, 1f)
                    drawContent()
                    drawGlassEdge(shape, stroke, style, edgeBase, if (dark) 0.5f else 0.8f)
                }
            }
            .squircleBorder(1.5.dp, edgeBase, corner)
            .semantics(mergeDescendants = true) {},
        colors = GlassCardDefaults.colors(color = surface),
        cornerRadius = corner,
        insideMargin = PaddingValues(),
    ) {
        when (content) {
            null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(preview.title), color = colors.onSurfaceVariantSummary, maxLines = 1)
            }
            is WidgetContent.Days -> if (preview == WidgetPreview.DayList) DayListSample(content.items)
                else CalendarSample(content.items.first(), mini = preview == WidgetPreview.MiniCalendar)
            is WidgetContent.CheckIn -> if (preview == WidgetPreview.CheckIn) CheckInSample(content)
                else CheckInDetailSample(content)
            is WidgetContent.Pomodoro -> PomodoroSample(content)
            is WidgetContent.Profile -> ProfileSample(content, avatarStore)
        }
    }
}

@Composable
private fun SampleText(
    text: String,
    size: Int,
    weight: FontWeight = FontWeight.Medium,
    color: Color = MiuixTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    minSize: Int = size,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontWeight = weight,
        style = TextStyle(letterSpacing = if (size >= 24) (-0.04).em else 0.em, fontFeatureSettings = "tnum"),
        fontSize = size.sp,
        autoSize = if (minSize < size) TextAutoSize.StepBased(minSize.sp, size.sp, 1.sp) else null,
        maxLines = 1,
    )
}

@Composable
private fun CalendarSample(event: WidgetDay, mini: Boolean) {
    val title = event.name
    val accent = MiuixTheme.colorScheme.primary
    Column(
        modifier = Modifier.fillMaxSize().padding(if (mini) UiSpacing.compactGap else UiSpacing.cardContent),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (mini) Arrangement.Center else Arrangement.SpaceBetween,
    ) {
        if (mini) {
            SampleText(title, 11, FontWeight.SemiBold, accent, minSize = 9)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.kubai_line_calendar_days), contentDescription = null,
                    tint = accent, modifier = Modifier.size(UiSpacing.cardMetricIcon),
                )
                Spacer(Modifier.width(UiSpacing.compactGap))
                val label = if (event.elapsed) R.string.day_detail_elapsed else R.string.day_detail_remaining
                SampleText(stringResource(label, title), 15, FontWeight.SemiBold, accent, minSize = 9)
            }
        }
        DayNumber(event, if (mini) 26 else 58, mini = mini)
        if (!mini) {
            SampleText(
                stringResource(R.string.solar_month_day, event.month, event.day), 13,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
    }
}

@Composable
private fun DayNumber(event: WidgetDay, size: Int, color: Color = MiuixTheme.colorScheme.onSurface, mini: Boolean = false) {
    val days = if (mini && event.elapsed) stringResource(R.string.widget_elapsed, event.days) else event.days.toString()
    Row(verticalAlignment = Alignment.CenterVertically) {
        SampleText(days, size, FontWeight.SemiBold, color, Modifier.weight(1f, fill = false).alignByBaseline(), minSize = 12)
        SampleText(
            pluralStringResource(R.plurals.widget_day_unit, event.days.toInt()), if (size > 32) 14 else 10, color = color,
            modifier = Modifier.alignByBaseline().padding(start = UiSpacing.compactGap),
        )
    }
}

@Composable
private fun DayListSample(days: List<WidgetDay>) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = UiSpacing.section, vertical = UiSpacing.inlineGap),
    ) {
        days.forEachIndexed { index, event ->
            if (index != 0) HorizontalDivider(color = colors.onSurface.copy(alpha = 0.09f))
            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val name = if (event.elapsed) stringResource(R.string.day_detail_elapsed, event.name) else event.name
                    SampleText(name, 15, FontWeight.SemiBold)
                    SampleText(
                        stringResource(R.string.solar_month_day, event.month, event.day), 11,
                        color = colors.onSurfaceSecondary,
                    )
                }
                DayNumber(event, 24, colors.primary)
            }
        }
    }
}

@Composable
private fun CheckInSample(item: WidgetContent.CheckIn) {
    Column(
        modifier = Modifier.fillMaxSize().padding(UiSpacing.cardContent),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        SampleText(item.name, 17, FontWeight.SemiBold, minSize = 11)
        CheckMark(size = 60.dp, done = item.done)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.kubai_solid_flame), contentDescription = null,
                tint = MiuixTheme.colorScheme.primary, modifier = Modifier.size(UiSpacing.cardCompactIcon),
            )
            Spacer(Modifier.width(UiSpacing.compactGap))
            SampleText(stringResource(R.string.widget_streak, item.streak), 13, minSize = 10)
        }
    }
}

@Composable
private fun CheckInDetailSample(item: WidgetContent.CheckIn) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().padding(UiSpacing.cardContent),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = UiSpacing.inlineGap), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SampleText(item.name, 20, FontWeight.SemiBold, minSize = 12)
                val status = if (item.done) R.string.check_in_done else R.string.check_in_today
                SampleText(stringResource(status), 13, color = colors.primary)
            }
            CheckMark(size = 48.dp, done = item.done)
        }
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            val metrics = listOf(
                R.string.check_in_streak to item.streak,
                R.string.check_in_this_month to item.month,
                R.string.check_in_total to item.total,
            )
            metrics.forEachIndexed { index, (label, count) ->
                if (index > 0) VerticalDivider(Modifier.fillMaxHeight(0.65f))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    SampleText(pluralStringResource(R.plurals.check_in_days, count, count), 17, FontWeight.SemiBold)
                    Spacer(Modifier.height(UiSpacing.compactGap))
                    SampleText(stringResource(label), 12, color = colors.onSurfaceSecondary, minSize = 10)
                }
            }
        }
    }
}

@Composable
private fun CheckMark(size: Dp, done: Boolean) {
    val colors = MiuixTheme.colorScheme
    val fill = if (done) colors.primary else colors.primary.copy(alpha = 0.1f)
    Box(Modifier.size(size).squircleBackground(fill, size / 2), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = remember(done) { (if (done) MiuixIcons.Symbol.Ok else MiuixIcons.Symbol.Add).toImageVector() },
            contentDescription = stringResource(if (done) R.string.check_in_marked else R.string.check_in_today),
            tint = if (done) colors.onPrimary else colors.primary,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}

@Composable
private fun PomodoroSample(content: WidgetContent.Pomodoro) {
    val settings = content.settings
    val colors = MiuixTheme.colorScheme
    val diameter = WidgetPreview.Pomodoro.height - UiSpacing.cardContent * 2
    Row(
        Modifier.fillMaxSize().padding(UiSpacing.cardContent),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { 1f },
                size = diameter,
                strokeWidth = UiSpacing.pomodoroRingWidth,
                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                    foregroundColor = colors.primary,
                    backgroundColor = colors.primary.copy(alpha = 0.16f),
                ),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SampleText(stringResource(R.string.widget_minutes, settings.focusMinutes), 32, FontWeight.SemiBold)
                SampleText(stringResource(R.string.pomodoro_focus), 13, color = colors.onSurfaceSecondary)
            }
        }
        Spacer(Modifier.width(UiSpacing.section))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            val rounds = settings.focusRounds
            SampleText(pluralStringResource(R.plurals.pomodoro_rounds, rounds, rounds), 18, FontWeight.SemiBold)
            Spacer(Modifier.height(UiSpacing.inlineGap))
            val short = stringResource(R.string.pomodoro_short_break)
            val long = stringResource(R.string.pomodoro_long_break)
            SampleText(stringResource(R.string.widget_break, short, settings.shortBreakMinutes), 13, color = colors.onSurfaceSecondary)
            Spacer(Modifier.height(UiSpacing.compactGap))
            SampleText(stringResource(R.string.widget_break, long, settings.longBreakMinutes), 13, color = colors.onSurfaceSecondary)
        }
    }
}

@Composable
private fun ProfileSample(item: WidgetContent.Profile, avatarStore: PersonAvatarStore?) {
    val name = item.name
    val relationship = item.relationship
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = UiSpacing.itemGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (avatarStore != null) key(item.id) {
            PersonAvatar(
                item.avatar, avatarStore, personMonogram(name), Modifier.size(44.dp),
                22.dp, colors.primary, colors.onPrimary,
            )
        } else Box(
            Modifier.size(44.dp).squircleBackground(colors.primary, 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            SampleText(personMonogram(name), 21, FontWeight.SemiBold, colors.onPrimary)
        }
        Spacer(Modifier.width(UiSpacing.itemGap))
        Column {
            SampleText(name, 16, FontWeight.SemiBold, minSize = 11)
            if (relationship.isNotBlank()) {
                Spacer(Modifier.height(UiSpacing.compactGap))
                SampleText(relationship, 12, color = colors.onSurfaceSecondary)
            }
        }
    }
}
