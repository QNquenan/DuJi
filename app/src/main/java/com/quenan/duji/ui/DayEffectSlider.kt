package com.quenan.duji.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DayEffectSlider(
    @StringRes label: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    default: Float,
    enabled: Boolean,
    percent: Boolean = false,
    signed: Boolean = false,
    suffix: String = if (percent) "%" else "",
    inputMaximum: Float = range.endInclusive,
    levels: List<String>? = null,
    bottomPadding: Dp = UiSpacing.inlineGap,
    @StringRes disabledReason: Int = R.string.appearance_wallpaper_required,
    onChange: (Float) -> Unit,
) {
    fun display(number: Float): String {
        val integer = (number * if (percent) 100f else 1f).roundToInt()
        return if (signed && integer > 0) "+$integer" else integer.toString()
    }
    fun quantize(number: Float) = if (percent) (number * 100).roundToInt() / 100f else number.roundToInt().toFloat()
    val input = rememberTextFieldState(display(value))
    var focused by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var raw by remember { mutableFloatStateOf(value.coerceIn(range)) }
    LaunchedEffect(value, focused, dragging) {
        if (!focused) input.setTextAndPlaceCursorAtEnd(display(value))
        if (!dragging) raw = value.coerceIn(range)
    }
    LaunchedEffect(input, focused, percent, inputMaximum) {
        if (focused) snapshotFlow { input.text.toString() }.collect { text ->
            val number = text.toFloatOrNull()?.takeIf { it.isFinite() }
            if (number != null) onChange(quantize((number / if (percent) 100f else 1f)
                .coerceIn(range.start, inputMaximum)))
        }
    }
    val color = MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f)
    val style = MiuixTheme.textStyles.main.copy(color = color, fontWeight = FontWeight.Medium)
    Column(Modifier.fillMaxWidth().padding(horizontal = UiSpacing.appearanceSliderInset)
        .padding(top = if (levels == null) UiSpacing.appearanceSliderInset else UiSpacing.inlineGap,
            bottom = bottomPadding)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = (UiSpacing.cardContent - UiSpacing.appearanceSliderInset)), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(label), style = style, modifier = Modifier.weight(1f))
            when {
                !enabled -> Text(stringResource(disabledReason),
                    color = color, style = MiuixTheme.textStyles.body2)
                levels != null -> Text(levels[value.roundToInt().coerceIn(levels.indices)], style = style)
                else -> {
                    BasicTextField(
                        state = input,
                        modifier = Modifier.width(UiSpacing.appearanceValueWidth).onFocusChanged { focused = it.isFocused },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        textStyle = style.copy(textAlign = TextAlign.End),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                    )
                    if (suffix.isNotEmpty()) Text(suffix, style = style,
                        modifier = Modifier.padding(start = UiSpacing.compactGap))
                }
            }
        }
        Slider(
            value = raw, valueRange = range, enabled = enabled,
            keyPoints = levels?.indices?.map { it.toFloat() } ?: listOf(default), showKeyPoints = true,
            magnetThreshold = if (levels == null) 0.05f else 0.01f,
            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
            onValueChange = {
                dragging = true
                raw = it
                val next = quantize(it)
                input.setTextAndPlaceCursorAtEnd(display(next))
                onChange(next)
            },
            onValueChangeFinished = { dragging = false },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
