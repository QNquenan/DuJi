package com.quenan.duji.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Picture
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.drawGlassEdge
import top.yukonga.miuix.kmp.material.drawGlassShadow
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.symbol.VariableSymbolPainter

internal class WidgetSurface(private val corner: Dp, val color: Color) {
    private val dark = color.luminance() < 0.5f
    private val shape = GlassShape(corner)
    private val shadow = GlassShadow(StatusColors.dayCardShadow, 0f, 6f, 24f, 0.5f)
    private val border = 2.dp
    private val outline = Path()
    private val edge = (if (dark) Color.White.copy(alpha = 0.08f) else StatusColors.dayCardShadow.copy(alpha = 0.16f))
        .compositeOver(color)
    private val highlight = Color.White.copy(alpha = if (dark) 0.28f else 0.9f).compositeOver(color)
    private val rim = Brush.linearGradient(listOf(highlight, edge, highlight))
    private val stroke = GlassEdgeStrokes.forTheme(dark).run {
        copy(width = 1.2.dp, bevel = 1.8.dp, color = this.color.copy(alpha = if (dark) 0.1f else 0.05f))
    }
    private val style = GlassDefaults.style(dark)

    inline fun DrawScope.drawPanel(glass: Boolean = true, content: () -> Unit) {
        if (glass) drawGlassShadow(shape, shadow, 1f)
        content()
        // 纯白卡面会让加法高光饱和，先在内沿留出明暗过渡。
        inset(border.toPx() / 2) {
            outline.rewind()
            outline.addSquircleRect(size.width, size.height, (corner - border / 2).toPx())
            drawPath(outline, rim, style = Stroke(border.toPx()))
        }
        if (glass) drawGlassEdge(shape, stroke, style, edge, if (dark) 0.8f else 1f)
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
            with(surface) {
                drawPanel(glass) {
                    val path = Path().apply { addSquircleRect(size.width, size.height, style.corner.toPx()) }
                    drawPath(path, surface.color)
                }
            }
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
        inset(size.width * (1f - UiSpacing.widgetMarkScale) / 2) {
            if (done) {
                with(VariableSymbolPainter(MiuixIcons.Symbol.Ok, size.width)) {
                    draw(size, colorFilter = ColorFilter.tint(Color(onAccent)))
                }
            } else {
                val icon = requireNotNull(getDrawable(R.drawable.kubai_solid_calendar_check)).mutate()
                icon.setTint(accent)
                icon.setBounds(0, 0, size.width.toInt(), size.height.toInt())
                drawIntoCanvas { icon.draw(it.nativeCanvas) }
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
