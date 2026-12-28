package com.quenan.duji.ui

import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.roundToInt
import kotlin.math.sqrt
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.HomeButton
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PomodoroAction(timer: PomodoroTimer, onToggle: () -> Unit, onReset: () -> Unit) {
    val label = when {
        timer.running -> R.string.pomodoro_pause
        timer.paused -> R.string.pomodoro_resume
        else -> timer.mode.start
    }
    val split by animateFloatAsState(
        targetValue = if (timer.active) 1f else 0f,
        animationSpec = tween(420),
        label = "pomodoroSplit",
    )
    val height = UiSpacing.pomodoroButtonHeight
    val colors = ButtonDefaults.buttonColorsPrimary()
    val stopVisible by remember { computedStateOf { split >= 0.75f } }
    Box(
        Modifier.size(UiSpacing.pomodoroButtonWidth, height).liquidBridge(colors.color) { split },
    ) {
        Box(
            Modifier.align(AbsoluteAlignment.CenterRight).size(height)
                .graphicsLayer { translationX = -size.width / 2f * (1f - split) }
                .squircleBackground(StatusColors.danger(), height / 2),
        ) {
            CapturedAnimatedVisibility(
                visible = timer.active && stopVisible,
                enter = fadeIn(tween(110)) + scaleIn(tween(150), initialScale = 0.65f),
                exit = fadeOut(tween(80)) + scaleOut(tween(90), targetScale = 0.65f),
            ) {
                IconButton(onClick = onReset, modifier = Modifier.size(height)) {
                    Icon(
                        imageVector = remember { MiuixIcons.Symbol.HomeButton.toImageVector() },
                        contentDescription = stringResource(R.string.pomodoro_reset),
                        tint = MiuixTheme.colorScheme.onError,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        Button(
            onClick = onToggle,
            modifier = Modifier.align(AbsoluteAlignment.CenterLeft).layout { measurable, constraints ->
                val reserved = ((constraints.maxHeight + UiSpacing.inlineGap.toPx()) * split).roundToInt()
                val width = (constraints.maxWidth - reserved).coerceAtLeast(0)
                val button = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                layout(button.width, button.height) { button.place(0, 0) }
            },
            cornerRadius = height / 2,
            colors = colors,
        ) {
            Icon(
                imageVector = remember(timer.running) {
                    (if (timer.running) MiuixIcons.Symbol.Pause else MiuixIcons.Symbol.Play).toImageVector()
                },
                contentDescription = null,
                tint = colors.contentColor,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = stringResource(label),
                style = MiuixTheme.textStyles.main,
                fontWeight = FontWeight.SemiBold,
                color = colors.contentColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(12.sp, MiuixTheme.textStyles.main.fontSize, 1.sp),
                modifier = Modifier.padding(start = UiSpacing.inlineGap),
            )
        }
    }
}

private fun Modifier.liquidBridge(color: Color, split: () -> Float) = drawWithCache {
    val bridge = Path()
    val radius = size.height / 2f
    val travel = size.height + UiSpacing.inlineGap.toPx()
    val release = size.height + UiSpacing.inlineGap.toPx() / 2f
    onDrawBehind {
        val progress = split()
        val left = size.width - radius - (travel * progress).roundToInt()
        val right = size.width - radius - radius * (1f - progress)
        val distance = right - left
        if (distance <= 0f || distance >= release) return@onDrawBehind

        // 连接处沿两侧圆弧的切线收窄，避免分离时出现尖角。
        val fraction = distance / release
        val x = radius * fraction * fraction
        val y = sqrt(radius * radius - x * x)
        val dx = (distance / 2f - x) * 0.85f
        val dy = (dx * x / y).coerceAtMost(y * 4f / 3f)
        val a = left + x
        val b = right - x
        val top = radius - y
        val bottom = radius + y
        bridge.rewind()
        bridge.moveTo(a, top)
        bridge.cubicTo(a + dx, top + dy, b - dx, top + dy, b, top)
        bridge.lineTo(b, bottom)
        bridge.cubicTo(b - dx, bottom - dy, a + dx, bottom - dy, a, bottom)
        bridge.close()
        drawPath(bridge, color)
    }
}
