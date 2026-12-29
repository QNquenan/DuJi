package com.quenan.duji.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue.COMPLEX_UNIT_DIP
import android.widget.RemoteViews
import androidx.core.os.BundleCompat
import com.quenan.duji.R

internal fun Context.widgetFrame(
    style: WidgetPreview,
    options: Bundle,
    colors: WidgetPalette,
    content: RemoteViews,
): RemoteViews {
    val width = style.width.value
    val height = style.height.value
    val surface = widgetSurface(style, colors.surface)
    val sizes = options.widgetSizes().ifEmpty {
        listOf(0.55f, 0.7f, 0.85f, 1f, 1.15f, 1.3f).map { SizeF(width * it, height * it) }
    }
    return RemoteViews(sizes.associateWith { size ->
        // 桌面网格的单元格未必是正方形，内容、背景和点击区域必须一起等比缩放。
        val scale = minOf(size.width / width, size.height / height)
        RemoteViews(packageName, R.layout.widget_frame).apply {
            setViewLayoutWidth(R.id.widget_panel, width, COMPLEX_UNIT_DIP)
            setViewLayoutHeight(R.id.widget_panel, height, COMPLEX_UNIT_DIP)
            setFloat(R.id.widget_panel, "setScaleX", scale)
            setFloat(R.id.widget_panel, "setScaleY", scale)
            setViewLayoutWidth(R.id.widget_surface, width + widgetShadowInset.value * 2, COMPLEX_UNIT_DIP)
            setViewLayoutHeight(R.id.widget_surface, height + widgetShadowInset.value * 2, COMPLEX_UNIT_DIP)
            setImageViewBitmap(R.id.widget_surface, surface)
            removeAllViews(R.id.widget_content)
            addView(R.id.widget_content, RemoteViews(content))
        }
    })
}

private fun Bundle.widgetSizes(): List<SizeF> {
    val sizes = BundleCompat.getParcelableArrayList(this, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        .orEmpty().filter { it.width > 0 && it.height > 0 }.distinct()
    if (sizes.isNotEmpty()) return sizes.take(16)
    val minWidth = getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat()
    val minHeight = getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).toFloat()
    val maxWidth = getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).toFloat()
    val maxHeight = getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat()
    return listOf(SizeF(minWidth, maxHeight), SizeF(maxWidth, minHeight))
        .filter { it.width > 0 && it.height > 0 }.distinct()
}
