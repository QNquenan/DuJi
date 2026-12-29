package com.quenan.duji.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object StatusColors {
    @Composable
    fun danger(): Color = MiuixTheme.colorScheme.error

    @Composable
    fun eventColor(argb: Int?): Color = argb?.let { Color(it) } ?: MiuixTheme.colorScheme.primary

    fun eventTitleColor(background: Color, surface: Color): Color =
        if (1.05f / (background.compositeOver(surface).luminance() + 0.05f) >= 3f) Color.White else Color.Black

    val dayCardShadow = Color.Black.copy(alpha = 0.08f)
    val widgetPendingIcon = Color(0xFFF57C00)
    fun widgetPending(onSurface: Color) = onSurface.copy(alpha = 0.55f)
    fun dayCardTextShadow(text: Color): Color =
        if (text.luminance() > 0.5f) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.35f)
    @Composable
    fun appearanceSheetCard(): Color = if (MiuixTheme.colorScheme.background.luminance() < 0.5f)
        Color(0xFF484848).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.65f)

    val appearanceBackground = Color(0xFF1A1A1A)
    val appearanceControl = Color(0xFF363636)
    val appearanceCancel = Color(0xFF5C5C5C)
    val appearanceContent = Color.White
    val appearanceRemove = Color(0xFFB71C1C)
    val appearanceScrim = Color.Black.copy(alpha = 0.4f)

    val settingsIcon = Color.White
    val settingsNotifications = Color(0xFFF3525A)
    val settingsWidgets = Color(0xFF18AE92)
    val settingsPersonalization = Color(0xFF8961ED)
    val settingsImportExport = Color(0xFFF59132)
    val settingsUpdates = Color(0xFF3985F5)
    val settingsAboutApp = Color(0xFF75849D)

    val updateLightSurface = Color(0xFFF4F4F4)
    fun updateFlipDim(dark: Boolean) = if (dark) Color(0xFF2C2C2C).copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.45f)
    fun updateStatusFill(dark: Boolean) = if (dark) Color(0xFF181818) else Color.White
    fun updateActionFill(dark: Boolean) = if (dark) Color(0xFF2E2E32) else Color.White
    fun updateActionText(dark: Boolean) = if (dark) Color.White else Color.Black

    @Composable
    fun eventTitleShadow(color: Color): Color =
        if (color.alpha > 0f) color.copy(alpha = color.alpha * 0.18f)
        else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f)

    val eventPresets = listOf(
        Color(0xFFEF6B73),
        Color(0xFFF2A65A),
        Color(0xFFE4C35B),
        Color(0xFF60B88A),
        Color(0xFF659EE8),
        Color(0xFFA383D5),
    )
}
