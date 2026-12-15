package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class DayCardItem(val key: String, val content: @Composable () -> Unit)

internal fun LazyListScope.dayCardGroup(
    key: String,
    rows: List<DayCardItem>,
    revealStartIndex: Int = 0,
    revealIndex: Int? = null,
    containerColor: @Composable () -> Color = { GlassCardDefaults.color() },
    cornerRadius: Dp = GlassCardDefaults.CornerRadius,
) {
    rows.forEachIndexed { index, row ->
        item(key = "$key/${row.key}") {
            val top = if (index == 0) cornerRadius else 0.dp
            val bottom = if (index == rows.lastIndex) cornerRadius else 0.dp
            val color = containerColor()
            DayRowReveal(
                index = revealIndex ?: (revealStartIndex + index),
                preparationIndex = revealStartIndex + index,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (index == rows.lastIndex) 12.dp else 0.dp)
                        .then(
                            if (top > 0.dp || bottom > 0.dp) {
                                Modifier.squircleSurface(color, top, top, bottom, bottom)
                            } else {
                                Modifier.background(color)
                            },
                        ),
                ) {
                    row.content()
                }
            }
        }
    }
}

@Composable
internal fun DayInputRow(
    title: String,
    state: TextFieldState,
    label: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textStyle: TextStyle? = null,
    titleFontWeight: FontWeight = FontWeight.Normal,
    readOnly: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val titleStyle = MiuixTheme.textStyles.main.copy(fontWeight = titleFontWeight)
        val valueStyle = MiuixTheme.textStyles.body2.copy(
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.End,
            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
        )
        Text(title, modifier = Modifier.weight(0.35f), style = titleStyle)
        // Miuix TextField 的内部装饰会收缩编辑区域，行内输入需直接约束底层编辑器宽度。
        BasicTextField(
            state = state,
            readOnly = readOnly,
            modifier = Modifier.weight(0.65f),
            textStyle = textStyle ?: valueStyle,
            cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = keyboardOptions,
            decorator = TextFieldDecorator { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                    propagateMinConstraints = true,
                ) {
                    if (state.text.isEmpty()) {
                        Text(
                            text = label,
                            modifier = Modifier.fillMaxWidth(),
                            style = valueStyle,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
internal fun DayValueRow(
    title: String,
    value: String?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    preview: @Composable (RowScope.() -> Unit)? = null,
) {
    BasicComponent(
        title = title,
        onClick = onClick,
        enabled = enabled,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        endActions = {
            preview?.invoke(this)
            if (value != null) {
                Text(
                    text = value,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    style = MiuixTheme.textStyles.body2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                modifier = Modifier.size(20.dp),
            )
        },
    )
}

@Composable
internal fun DayDialogActions(onCancel: () -> Unit, onConfirm: () -> Unit, enabled: Boolean = true) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        GlassDialogButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.cancel))
        }
        Box(Modifier.width(12.dp))
        GlassDialogButton(
            onClick = onConfirm,
            modifier = Modifier.weight(1f),
            role = GlassDialogButtonRole.Primary,
            enabled = enabled,
        ) {
            Text(stringResource(R.string.confirm))
        }
    }
}
