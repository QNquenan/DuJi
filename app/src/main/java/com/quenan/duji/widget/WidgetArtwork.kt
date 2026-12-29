package com.quenan.duji.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Picture
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.drawGlassEdge
import top.yukonga.miuix.kmp.material.drawGlassShadow
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.symbol.VariableSymbolPainter

internal class WidgetSurface(corner: Dp, val color: Color) {
    // 加法高光在纯白上会饱和，着色器和描边需使用相同的略暗底色。
    val edge = StatusColors.dayCardShadow.compositeOver(color)
    val border = 1.5.dp
    private val dark = color.luminance() < 0.5f
    private val shape = GlassShape(corner)
    private val shadow = GlassShadow(StatusColors.dayCardShadow, 0f, 6f, 24f, 0.5f)
    private val stroke = if (dark) GlassEdgeStrokes.MiddleDark else GlassEdgeStrokes.MiddleLight.run {
        copy(color = this.color.copy(alpha = 0.02f))
    }
    private val style = GlassDefaults.style(dark)

    inline fun DrawScope.drawPanel(content: () -> Unit) {
        drawGlassShadow(shape, shadow, 1f)
        content()
        drawGlassEdge(shape, stroke, style, edge, if (dark) 0.5f else 0.8f)
    }
}

internal val widgetShadowInset = 10.dp
private data class SurfaceKey(val width: Dp, val height: Dp, val density: Float, val color: Int)
private val surfaces = LruCache<SurfaceKey, Bitmap>(4)

internal fun Context.widgetSurface(style: WidgetPreview, color: Int): Bitmap {
    val key = SurfaceKey(style.width, style.height, resources.displayMetrics.density, color)
    surfaces.get(key)?.let { return it }
    val surface = WidgetSurface(style.corner, Color(color))
    fun render(glass: Boolean) = artwork(style.width + widgetShadowInset * 2, style.height + widgetShadowInset * 2) {
        inset(widgetShadowInset.toPx()) {
            fun drawCard() {
                inset(surface.border.toPx() / 2) {
                    val outline = Path().apply {
                        addSquircleRect(size.width, size.height, (style.corner - surface.border / 2).toPx())
                    }
                    drawPath(outline, surface.edge, style = Stroke(surface.border.toPx()))
                }
                val path = Path().apply { addSquircleRect(size.width, size.height, style.corner.toPx()) }
                drawPath(path, surface.color)
            }
            if (glass) with(surface) { drawPanel { drawCard() } } else drawCard()
        }
    }
    val bitmap = try {
        render(glass = true)
    } catch (error: RuntimeException) {
        Log.w("DujiWidgets", "Glass rendering unavailable", error)
        render(glass = false)
    }
    surfaces.put(key, bitmap)
    return bitmap
}

internal fun Context.widgetCheckMark(diameter: Dp, done: Boolean, accent: Int, onAccent: Int): Bitmap =
    artwork(diameter, diameter) {
        val primary = Color(accent)
        drawCircle(if (done) primary else primary.copy(alpha = 0.1f))
        val symbol = if (done) MiuixIcons.Symbol.Ok else MiuixIcons.Symbol.Add
        val tint = ColorFilter.tint(if (done) Color(onAccent) else primary)
        inset(size.width * (1f - UiSpacing.widgetMarkScale) / 2) {
            with(VariableSymbolPainter(symbol, size.width)) {
                draw(size, colorFilter = tint)
            }
        }
    }

private fun Context.artwork(width: Dp, height: Dp, draw: DrawScope.() -> Unit): Bitmap {
    val density = Density(resources.displayMetrics.density)
    val w = with(density) { width.roundToPx() }
    val h = with(density) { height.roundToPx() }
    // Picture 让玻璃着色器先在 GPU 绘制，桌面只需接收普通位图。
    val picture = Picture()
    val canvas = Canvas(picture.beginRecording(w, h))
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, canvas, Size(w.toFloat(), h.toFloat()), draw)
    picture.endRecording()
    return Bitmap.createBitmap(picture, w, h, Bitmap.Config.ARGB_8888)
}
