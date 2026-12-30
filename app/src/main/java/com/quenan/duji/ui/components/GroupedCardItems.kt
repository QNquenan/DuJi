package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.groupedCardItems(
    rows: List<DayCardItem>,
    horizontalPadding: Dp = UiSpacing.pageHorizontal,
    cornerRadius: Dp = CardDefaults.CornerRadius,
    segmentSurface: (@Composable (top: Dp, bottom: Dp) -> Modifier)? = null,
) {
    rows.forEachIndexed { index, row ->
        item(key = row.key, contentType = "cardSegment") {
            val color = MiuixTheme.colorScheme.surfaceContainer
            val top = if (index == 0) cornerRadius else 0.dp
            val bottom = if (index == rows.lastIndex) cornerRadius else 0.dp
            Box(
                Modifier.fillMaxWidth().padding(horizontal = horizontalPadding)
                    .padding(bottom = if (index == rows.lastIndex) UiSpacing.cardGap else 0.dp)
                    .then(if (segmentSurface == null && index != rows.lastIndex) Modifier.drawBehind {
                        drawRect(color, topLeft = Offset(0f, size.height), size = Size(size.width, 2f))
                    } else Modifier)
                    .then(if (segmentSurface != null) {
                        segmentSurface(top, bottom)
                    } else if (top > 0.dp || bottom > 0.dp) {
                        Modifier.squircleSurface(color, top, top, bottom, bottom)
                    } else Modifier.background(color)),
            ) {
                row.content()
            }
        }
    }
}
