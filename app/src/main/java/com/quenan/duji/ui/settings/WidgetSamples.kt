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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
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
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun WidgetSample(preview: WidgetPreview, backdrop: Backdrop?, dark: Boolean) {
    val corner = if (preview.columns == 1) UiSpacing.widgetSmallCorner else UiSpacing.widgetCorner
    val surface = MiuixTheme.colorScheme.surfaceContainer
    val shape = remember(corner) { GlassShape(corner) }
    val style = remember(dark) {
        val base = GlassDefaults.style(dark)
        base.copy(
            blend = base.blend.copy(amount = 0f, saturation = 1f, brightness = 0f),
            inner = base.inner.copy(tintStrength = 0f, colorMix = 0f, colorWhite = 1f, colorPow = 1f),
            background = base.background.copy(saturation = 1f, burn = 1f),
            edge = base.edge.copy(width = 30f, thickness = 40f),
        )
    }
    val material = remember(surface) {
        GlassMaterial(
            blurRadius = 12.dp,
            first = GlassColorLayer(surface.copy(alpha = 0.36f), GlassColorBlendMode.SrcOver),
        )
    }
    GlassCard(
        modifier = Modifier.size(preview.width, preview.height)
            .then(if (backdrop == null) Modifier else Modifier.glass(backdrop, shape, style, material = material))
            .semantics(mergeDescendants = true) {},
        colors = GlassCardDefaults.colors(surface.copy(alpha = if (backdrop == null) 0.78f else 0.14f)),
        cornerRadius = corner,
        insideMargin = PaddingValues(),
    ) {
        when (preview) {
            WidgetPreview.Calendar -> CalendarSample()
            WidgetPreview.MiniCalendar -> CalendarSample(mini = true)
            WidgetPreview.DayList -> DayListSample()
            WidgetPreview.CheckIn -> CheckInSample()
            WidgetPreview.CheckInList -> CheckInListSample()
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

private data class SampleDay(@StringRes val name: Int, val days: Int, val month: Int, val day: Int, val accent: Color)

private val sampleDays = listOf(
    SampleDay(R.string.widget_trip, 12, 6, 21, StatusColors.settingsUpdates),
    SampleDay(R.string.widget_birthday, 18, 6, 27, StatusColors.settingsNotifications),
    SampleDay(R.string.widget_festival, 28, 7, 7, StatusColors.settingsPersonalization),
)

@Composable
private fun CalendarSample(mini: Boolean = false) {
    val event = sampleDays.first()
    val title = stringResource(event.name)
    val accent = lerp(event.accent, MiuixTheme.colorScheme.onSurface, 0.48f)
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
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun DayNumber(days: Int, size: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SampleText(days.toString(), size, FontWeight.SemiBold, modifier = Modifier.alignByBaseline())
        SampleText(
            stringResource(R.string.day_unit), if (size > 32) 14 else 10,
            modifier = Modifier.alignByBaseline().padding(start = UiSpacing.compactGap),
        )
    }
}

@Composable
private fun DayListSample() {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = UiSpacing.inlineGap, vertical = UiSpacing.section),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        sampleDays.forEachIndexed { index, event ->
            if (index != 0) {
                VerticalDivider(Modifier.fillMaxHeight(0.7f), color = colors.onSurface.copy(alpha = 0.16f))
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = UiSpacing.compactGap),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                val accent = lerp(event.accent, colors.onSurface, 0.48f)
                SampleText(stringResource(event.name), 14, FontWeight.SemiBold, accent, minSize = 11)
                DayNumber(event.days, 36)
                SampleText(
                    stringResource(R.string.solar_month_day, event.month, event.day), 12,
                    color = colors.onSurface.copy(alpha = 0.72f),
                )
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
        CheckMark(checked = true, size = 60.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.kubai_solid_flame), contentDescription = null,
                tint = StatusColors.settingsImportExport, modifier = Modifier.size(UiSpacing.cardCompactIcon),
            )
            Spacer(Modifier.width(UiSpacing.compactGap))
            SampleText(stringResource(R.string.widget_streak, 16), 13)
        }
    }
}

@Composable
private fun CheckInListSample() {
    Column(
        modifier = Modifier.fillMaxSize().padding(UiSpacing.cardContent),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SampleText(stringResource(R.string.check_in_today), 16, FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            SampleText("2 / 3", 14, color = MiuixTheme.colorScheme.onSurfaceSecondary)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = UiSpacing.compactGap)) {
            listOf(R.string.widget_read, R.string.widget_run, R.string.widget_sleep).forEachIndexed { index, item ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    CheckMark(checked = index < 2, size = 44.dp)
                    Spacer(Modifier.height(UiSpacing.inlineGap))
                    SampleText(stringResource(item), 14)
                }
            }
        }
    }
}

@Composable
private fun CheckMark(checked: Boolean, size: Dp) {
    val fill = if (checked) Modifier.squircleBackground(StatusColors.settingsWidgets, size / 2)
    else Modifier.squircleBorder(2.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.32f), size / 2)
    Box(Modifier.size(size).then(fill), contentAlignment = Alignment.Center) {
        if (checked) {
            Icon(
                imageVector = remember { MiuixIcons.Symbol.Ok.toImageVector() },
                contentDescription = stringResource(R.string.check_in_marked),
                tint = StatusColors.settingsIcon,
                modifier = Modifier.size(size * 0.62f),
            )
        }
    }
}

@Composable
private fun PomodoroSample() {
    val accent = StatusColors.settingsNotifications
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { 0.75f },
            size = WidgetPreview.Pomodoro.width - UiSpacing.cardContent * 2,
            strokeWidth = UiSpacing.pomodoroRingWidth,
            colors = ProgressIndicatorDefaults.progressIndicatorColors(
                foregroundColor = accent,
                backgroundColor = accent.copy(alpha = 0.16f),
            ),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painterResource(R.drawable.kubai_solid_timer), contentDescription = null,
                tint = accent, modifier = Modifier.size(UiSpacing.cardMetricIcon),
            )
            SampleText("18:45", 32, FontWeight.SemiBold)
            SampleText(stringResource(R.string.pomodoro_focus), 12)
        }
    }
}

@Composable
private fun ProfileSample() {
    val name = stringResource(R.string.widget_name)
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = UiSpacing.compactGap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(46.dp).squircleBackground(StatusColors.settingsPersonalization, 23.dp),
            contentAlignment = Alignment.Center,
        ) {
            SampleText(personMonogram(name), 22, FontWeight.SemiBold, StatusColors.settingsIcon)
        }
        Spacer(Modifier.height(UiSpacing.itemGap))
        SampleText(name, 15, FontWeight.SemiBold)
        Spacer(Modifier.height(UiSpacing.compactGap))
        SampleText(stringResource(R.string.widget_friend), 11, color = MiuixTheme.colorScheme.onSurfaceSecondary)
    }
}
