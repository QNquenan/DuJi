package com.quenan.duji.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PomodoroDial(
    timer: PomodoroTimer,
    rounds: Int,
    duration: Long,
    remaining: LongState,
    diameter: Dp,
    onDurationClick: () -> Unit,
    onRoundsClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accent = colors.primary
    val ring = minOf(UiSpacing.pomodoroRingWidth, diameter * 0.03f)
    val progress = { remaining.longValue.toFloat() / duration }
    val editRounds = Modifier.squircleSurface(Color.Transparent, UiSpacing.cardContent)
        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.pomodoro_edit_rounds), onClick = onRoundsClick)
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = progress,
            size = diameter,
            strokeWidth = ring,
            colors = ProgressIndicatorDefaults.progressIndicatorColors(
                foregroundColor = accent,
                backgroundColor = accent.copy(alpha = 0.14f),
            ),
            modifier = Modifier.clearAndSetSemantics {}.graphicsLayer()
                .dialMarks(ring, colors.onSurface, colors.onPrimary, progress),
        )
        Text(
            text = stringResource(
                if (timer.paused) R.string.pomodoro_paused else R.string.pomodoro_round, timer.round, rounds,
            ),
            color = colors.onSurfaceSecondary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(11.sp, 16.sp, 1.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(y = -diameter * 0.22f).fillMaxWidth(0.64f)
                .heightIn(max = diameter * 0.12f).then(editRounds),
        )
        PomodoroDigits(remaining, diameter, timer.running, if (timer.active) null else onDurationClick)
        val dot = UiSpacing.pomodoroRoundDot
        val width = diameter * 0.54f
        val filled = if (timer.mode == PomodoroMode.FOCUS) timer.round else timer.completed
        Row(
            modifier = Modifier.offset(y = diameter * 0.22f).width(width).height(diameter * 0.12f)
                .clearAndSetSemantics {}.then(editRounds),
            horizontalArrangement = Arrangement.spacedBy(UiSpacing.inlineGap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dot * (rounds + 2) + UiSpacing.inlineGap * (rounds - 1) <= width) {
                repeat(rounds) { index ->
                    val current = timer.mode == PomodoroMode.FOCUS && index == timer.completed
                    val fill = if (index < filled) accent else colors.onSurface.copy(alpha = 0.14f)
                    Spacer(Modifier.width(if (current) dot * 3 else dot).height(dot).squircleBackground(fill, dot / 2))
                }
            } else {
                LinearProgressIndicator(progress = { filled.toFloat() / rounds }, height = dot)
            }
        }
    }
}

@Composable
private fun PomodoroDigits(remaining: LongState, diameter: Dp, running: Boolean, onClick: (() -> Unit)?) {
    val totalSeconds = remember(remaining) { computedStateOf { (remaining.longValue + 999) / 1_000 } }.value
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val description = stringResource(R.string.pomodoro_remaining, minutes, seconds)
    val edit = if (onClick == null) Modifier else Modifier
        .squircleSurface(Color.Transparent, UiSpacing.cardContent)
        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.pomodoro_duration), onClick = onClick)
    val time = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    Row(
        modifier = Modifier.fillMaxWidth(0.74f).heightIn(max = diameter * 0.32f)
            .then(edit)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.Absolute.Left,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (digit in time) {
            val cell = Modifier.weight(if (digit == ':') 0.5f else 1f)
            if (!running || digit == ':') {
                PomodoroDigit(digit, cell)
                continue
            }
            AnimatedContent(
                targetState = digit,
                modifier = cell.clipToBounds(),
                transitionSpec = {
                    val enter = slideInVertically(tween(300)) { -it }
                    val exit = slideOutVertically(tween(300)) { it }
                    (enter togetherWith exit).using(null)
                },
                contentAlignment = Alignment.Center,
                label = "pomodoroDigit",
            ) { value -> PomodoroDigit(value, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun PomodoroDigit(value: Char, modifier: Modifier) {
    Text(
        text = value.toString(),
        modifier = modifier,
        color = MiuixTheme.colorScheme.onSurface,
        style = TextStyle(fontFeatureSettings = "tnum", letterSpacing = (-0.04).em),
        fontWeight = FontWeight.Normal,
        autoSize = TextAutoSize.StepBased(24.sp, 104.sp, 2.sp),
        maxLines = 1,
        textAlign = TextAlign.Center,
    )
}

private fun Modifier.dialMarks(ring: Dp, ink: Color, marker: Color, progress: () -> Float) = drawWithCache {
    val major = Path()
    val minor = Path()
    val stroke = ring.toPx()
    val radius = size.minDimension / 2f - stroke * 2.25f
    repeat(60) { index ->
        val angle = index * PI / 30
        val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
        val hour = index % 5 == 0
        val start = size.center + direction * radius
        val end = start - direction * (if (hour) stroke else stroke * 0.5f)
        val marks = if (hour) major else minor
        marks.moveTo(start.x, start.y)
        marks.lineTo(end.x, end.y)
    }
    val thick = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
    val thin = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
    onDrawWithContent {
        drawPath(minor, ink, alpha = 0.14f, style = thin)
        drawPath(major, ink, alpha = 0.32f, style = thick)
        drawContent()
        rotate(360f * progress()) {
            drawCircle(marker, stroke * 0.25f, Offset(center.x, stroke / 2f))
        }
    }
}
