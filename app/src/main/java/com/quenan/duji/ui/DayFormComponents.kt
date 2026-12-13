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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class DayCardItem(val key: String, val content: @Composable () -> Unit)

internal fun LazyListScope.dayCardGroup(key: String, rows: List<DayCardItem>) {
    rows.forEachIndexed { index, row ->
        item(key = "$key/${row.key}") {
            val top = if (index == 0) GlassCardDefaults.CornerRadius else 0.dp
            val bottom = if (index == rows.lastIndex) GlassCardDefaults.CornerRadius else 0.dp
            val color = GlassCardDefaults.color()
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

@Composable
internal fun DayInputRow(
    title: String,
    state: TextFieldState,
    label: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingAction: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val textStyle = MiuixTheme.textStyles.main.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Text(title, modifier = Modifier.weight(0.35f), style = textStyle)
        Box(modifier = Modifier.weight(0.65f), contentAlignment = Alignment.CenterEnd) {
            GlassTextField(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                insideMargin = DpSize.Zero,
                colors = GlassTextFieldDefaults.textFieldColors(
                    backgroundColor = Color.Transparent,
                    borderColor = Color.Transparent,
                ),
                textStyle = textStyle.copy(textAlign = TextAlign.End),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = keyboardOptions,
            )
            if (state.text.isEmpty()) {
                Text(
                    text = label,
                    style = textStyle,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.End,
                )
            }
        }
        trailingAction?.invoke()
    }
}

@Composable
internal fun DayValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    preview: @Composable (RowScope.() -> Unit)? = null,
) {
    BasicComponent(
        title = title,
        onClick = onClick,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        endActions = {
            preview?.invoke(this)
            Text(
                text = value,
                modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                style = MiuixTheme.textStyles.body2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
