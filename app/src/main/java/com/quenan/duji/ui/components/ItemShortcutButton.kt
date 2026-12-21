package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun ItemShortcutButton(
    icon: VariableSymbol, label: String, enabled: Boolean, destructive: Boolean = false, onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.size(UiSpacing.dayShortcutItemWidth, UiSpacing.dayShortcutItemHeight),
        cornerRadius = UiSpacing.dayShortcutItemCorner,
        insideMargin = PaddingValues(),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = { if (enabled) onClick() },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = remember(icon) { icon.toImageVector() },
                contentDescription = label,
                tint = if (destructive) StatusColors.danger() else MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(UiSpacing.dayShortcutIcon),
            )
        }
    }
}
