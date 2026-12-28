package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.glassSurface
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun BoxWithConstraintsScope.ItemShortcutToolbar(
    bounds: Rect,
    expandedScale: Float,
    buttonCount: Int,
    backdrop: Backdrop?,
    progress: () -> Float,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val insets = WindowInsets.systemBars.asPaddingValues()
    val menuWidth = UiSpacing.dayShortcutItemWidth * buttonCount + UiSpacing.dayShortcutPadding * 2
    val menuHeight = UiSpacing.dayShortcutItemHeight + UiSpacing.dayShortcutPadding * 2
    val margin = UiSpacing.pageHorizontal
    val topLimit = insets.calculateTopPadding() + margin
    val bottomLimit = maxHeight - insets.calculateBottomPadding() - margin - menuHeight
    val left = with(density) { bounds.center.x.toDp() - menuWidth / 2 }
        .coerceIn(margin, (maxWidth - menuWidth - margin).coerceAtLeast(margin))
    val expansion = (expandedScale - 1f) / 2
    val cardTop = with(density) { (bounds.top - bounds.height * expansion).toDp() }
    val cardBottom = with(density) { (bounds.bottom + bounds.height * expansion).toDp() }
    val above = cardTop - UiSpacing.inlineGap - menuHeight >= topLimit
    val top = (if (above) cardTop - UiSpacing.inlineGap - menuHeight else cardBottom + UiSpacing.inlineGap)
        .coerceIn(topLimit, bottomLimit.coerceAtLeast(topLimit))
    val surface = glassSurface(backdrop, GlassPopupDefaults.visuals(shadow = null), UiSpacing.dayShortcutCorner)
    Row(
        Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(left, top).graphicsLayer {
            alpha = progress()
            scaleX = 0.8f + alpha * 0.2f
            scaleY = scaleX
            transformOrigin = TransformOrigin(0.5f, if (above) 1f else 0f)
        }.then(surface(GlassShape(UiSpacing.dayShortcutCorner)))
            .padding(UiSpacing.dayShortcutPadding),
    ) {
        content()
    }
}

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
