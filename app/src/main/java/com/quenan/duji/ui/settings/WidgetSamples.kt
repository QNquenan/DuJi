package com.quenan.duji.ui

import androidx.annotation.StringRes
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
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Play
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
        when (preview) {
            WidgetPreview.Calendar -> CalendarSample()
            WidgetPreview.MiniCalendar -> CalendarSample(mini = true)
            WidgetPreview.DayList -> DayListSample()
            WidgetPreview.CheckIn -> CheckInSample()
            WidgetPreview.CheckInDetail -> CheckInDetailSample()
            WidgetPreview.Pomodoro -> PomodoroSample()
            WidgetPreview.Profile -> ProfileSample()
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

private data class SampleDay(@StringRes val name: Int, val days: Int, val month: Int, val day: Int)

private val sampleDays = listOf(
    SampleDay(R.string.widget_trip, 12, 6, 21),
    SampleDay(R.string.widget_birthday, 18, 6, 27),
    SampleDay(R.string.widget_festival, 28, 7, 7),
)

@Composable
private fun CalendarSample(mini: Boolean = false) {
    val event = sampleDays.first()
    val title = stringResource(event.name)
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
                SampleText(stringResource(R.string.day_detail_remaining, title), 15, FontWeight.SemiBold, accent, minSize = 9)
            }
        }
        DayNumber(event.days, if (mini) 26 else 58)
        if (!mini) {
            SampleText(
                stringResource(R.string.solar_month_day, event.month, event.day), 13,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
    }
}

@Composable
private fun DayNumber(days: Int, size: Int, color: Color = MiuixTheme.colorScheme.onSurface) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SampleText(days.toString(), size, FontWeight.SemiBold, color, Modifier.alignByBaseline())
        SampleText(
            stringResource(R.string.day_unit), if (size > 32) 14 else 10, color = color,
            modifier = Modifier.alignByBaseline().padding(start = UiSpacing.compactGap),
        )
    }
}

@Composable
private fun DayListSample() {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = UiSpacing.section, vertical = UiSpacing.inlineGap),
    ) {
        sampleDays.forEachIndexed { index, event ->
            if (index != 0) HorizontalDivider(color = colors.onSurface.copy(alpha = 0.09f))
            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SampleText(stringResource(event.name), 15, FontWeight.SemiBold)
                    SampleText(
                        stringResource(R.string.solar_month_day, event.month, event.day), 11,
                        color = colors.onSurfaceSecondary,
                    )
                }
                DayNumber(event.days, 24, colors.primary)
            }
        }
    }
}

@Composable
private fun CheckInSample() {
    Column(
        modifier = Modifier.fillMaxSize().padding(UiSpacing.cardContent),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        SampleText(stringResource(R.string.widget_read), 17, FontWeight.SemiBold)
        CheckMark(size = 60.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.kubai_solid_flame), contentDescription = null,
                tint = MiuixTheme.colorScheme.primary, modifier = Modifier.size(UiSpacing.cardCompactIcon),
            )
            Spacer(Modifier.width(UiSpacing.compactGap))
            SampleText(stringResource(R.string.widget_streak, 16), 13)
        }
    }
}

@Composable
private fun CheckInDetailSample() {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().padding(UiSpacing.cardContent),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = UiSpacing.inlineGap), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SampleText(stringResource(R.string.widget_read), 20, FontWeight.SemiBold)
                SampleText(stringResource(R.string.check_in_done), 13, color = colors.primary)
            }
            CheckMark(size = 48.dp)
        }
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            val metrics = listOf(
                R.string.check_in_streak to 16,
                R.string.check_in_this_month to 9,
                R.string.check_in_total to 128,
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
private fun CheckMark(size: Dp) {
    val colors = MiuixTheme.colorScheme
    Box(Modifier.size(size).squircleBackground(colors.primary, size / 2), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = remember { MiuixIcons.Symbol.Ok.toImageVector() },
            contentDescription = stringResource(R.string.check_in_marked),
            tint = colors.onPrimary,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}

@Composable
private fun PomodoroSample() {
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
                SampleText("25:00", 32, FontWeight.SemiBold)
                SampleText(stringResource(R.string.pomodoro_focus), 13, color = colors.onSurfaceSecondary)
            }
        }
        Spacer(Modifier.width(UiSpacing.section))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            SampleText(stringResource(R.string.pomodoro_round, 1, 4), 14)
            Spacer(Modifier.height(UiSpacing.itemGap))
            Button(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                cornerRadius = 22.dp,
                insideMargin = PaddingValues(horizontal = UiSpacing.inlineGap),
                colors = ButtonDefaults.buttonColorsPrimary(
                    disabledColor = colors.primary,
                    disabledContentColor = colors.onPrimary,
                ),
            ) {
                Icon(
                    imageVector = remember { MiuixIcons.Symbol.Play.toImageVector() },
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(UiSpacing.cardMetricIcon),
                )
                Spacer(Modifier.width(UiSpacing.inlineGap))
                SampleText(stringResource(R.string.pomodoro_start_focus), 15, FontWeight.SemiBold, colors.onPrimary)
            }
        }
    }
}

@Composable
private fun ProfileSample() {
    val name = stringResource(R.string.widget_name)
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = UiSpacing.itemGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).squircleBackground(colors.primary, 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            SampleText(personMonogram(name), 21, FontWeight.SemiBold, colors.onPrimary)
        }
        Spacer(Modifier.width(UiSpacing.itemGap))
        Column {
            SampleText(name, 16, FontWeight.SemiBold)
            Spacer(Modifier.height(UiSpacing.compactGap))
            SampleText(stringResource(R.string.widget_friend), 12, color = colors.onSurfaceSecondary)
        }
    }
}
