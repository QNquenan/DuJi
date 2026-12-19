package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun rememberSheetSceneBackdrop(page: Backdrop?, panel: LayerBackdrop): Backdrop {
    val background = MiuixTheme.colorScheme.surface.copy(alpha = 1f)
    return remember(page, panel, background) {
        object : Backdrop {
            override val isCoordinatesDependent = true
            override val backdropCoordinates: LayoutCoordinates? get() = page?.backdropCoordinates
            override val offsetResidualX: Float get() = page?.offsetResidualX ?: 0f
            override val offsetResidualY: Float get() = page?.offsetResidualY ?: 0f

            override fun DrawScope.drawBackdrop(
                density: Density,
                coordinates: LayoutCoordinates?,
                layerBlock: (GraphicsLayerScope.() -> Unit)?,
                downscaleFactor: Float,
            ) {
                // 二级弹层可能高于一级面板，面板边界之外也必须有完整的页面采样。
                val padding = ((density as? BackdropEffectScope)?.padding ?: 0f) / downscaleFactor
                drawRect(
                    color = background,
                    topLeft = Offset(-padding, -padding),
                    size = Size(size.width + padding * 2f, size.height + padding * 2f),
                )
                page?.let { with(it) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) } }
                with(panel) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
            }
        }
    }
}
