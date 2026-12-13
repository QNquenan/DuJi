package com.quenan.duji.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal object StatusColors {
    fun eventContent(background: Color): Color =
        if (background.luminance() > 0.179f) Color.Black else Color.White

    val eventPresets = listOf(
        Color(0xFFEF6B73),
        Color(0xFFF2A65A),
        Color(0xFFE4C35B),
        Color(0xFF60B88A),
        Color(0xFF659EE8),
        Color(0xFFA383D5),
    )
}
