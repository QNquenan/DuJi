package com.quenan.duji.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object StatusColors {
    @Composable
    fun eventColor(argb: Int?): Color = argb?.let { Color(it) } ?: MiuixTheme.colorScheme.primary

    val eventPresets = listOf(
        Color(0xFFEF6B73),
        Color(0xFFF2A65A),
        Color(0xFFE4C35B),
        Color(0xFF60B88A),
        Color(0xFF659EE8),
        Color(0xFFA383D5),
    )
}
