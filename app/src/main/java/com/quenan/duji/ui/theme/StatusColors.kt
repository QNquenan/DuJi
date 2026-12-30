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
    val onboardingBackground = listOf(Color(0xFFE3EEFF), Color(0xFFEFF6FF), Color(0xFFF8FBFF))
    val onboardingGlow = listOf(
        Color(0xFF998FEF), Color(0xFFE58BA7), Color(0xFFFFAD5B), Color(0xFFA5DD63), Color(0xFF1284C6),
    )
    val onboardingHighlight = listOf(
        Color(0xFF98AAFA), Color(0xFFD5A2E6), Color(0xFFFFD2C6), Color(0xFFECE071), Color(0xFF49D0D0),
    )
    val onboardingMark = Color(0xFF454367)
    val onboardingMarkShade = Color(0x85404040)
    val onboardingMarkLight = Color(0x4DCCCCCC)
    val onboardingMarkGlow = Color(0xBF4D4D4D)
    val onboardingArrow = Color(0xFF6B5A42)
    val onboardingCard = Color.White.copy(alpha = 0.85f)
    val onboardingGlass = Color.White.copy(alpha = 0.4f)
    val onboardingText = Color.Black.copy(alpha = 0.9f)
    val onboardingSummary = Color.Black.copy(alpha = 0.48f)
    val onboardingIcon = Color(0xFF3482FF)
    val aboutRevoke = Color(0xFFF44336)
    val aboutLightCard = listOf(Color(0x340034F9), Color(0xB3FFFFFF))
    val aboutDarkCard = listOf(Color(0x4DA9A9A9), Color(0x1A9C9C9C))
    val aboutLightName = listOf(Color(0xCC4A4A4A), Color(0xFF4F4F4F), Color(0xFF1AF200))
    val aboutDarkName = listOf(Color(0xE6A1A1A1), Color(0x4DE6E6E6), Color(0xFF1AF500))

    fun aboutGradient(dark: Boolean, wide: Boolean): List<Color> = when {
        dark && wide -> listOf(
            Color(0x801226C9), Color(0x801C29D4), Color(0x800F40D6), Color(0x80A8429E),
            Color(0x66A8429E), Color(0x800F40D6), Color(0x8000A3F5), Color(0x80242E8C),
            Color(0x80944DBD), Color(0x801C29D4), Color(0x80A8429E), Color(0x99452E99),
        )
        dark -> listOf(
            Color(0x801226C9), Color(0x809E36AB), Color(0x800F40D6), Color(0x800033C7),
            Color(0x66330FE0), Color(0x804D248C), Color(0x8000A3F5), Color(0x661C29D4),
            Color(0x66944DBD), Color(0x80452E99), Color(0x80A8429E), Color(0x991F29B3),
        )
        wide -> listOf(
            Color(0xFFA8BFFF), Color(0xFFFFDBE8), Color(0xFFBDC2FF), Color(0xFFF7C4D6),
            Color(0xFFFCC4DB), Color(0xFFBDC2FF), Color(0xFFB8BDFF), Color(0xFFFAC2CC),
            Color(0xFFF7C9D9), Color(0xFFA6ADFA), Color(0xFFA8C4FF), Color(0xFFB8BAFA),
        )
        else -> listOf(
            Color(0xFF94BDFF), Color(0xFFFFE6ED), Color(0xFFBDC2FF), Color(0xFFF7C4D6),
            Color(0xFFFFE6F0), Color(0xFFFFD6E3), Color(0xFFF7BAD1), Color(0xFFA3A6FA),
            Color(0xFFFADBE6), Color(0xFF99BAFA), Color(0xFFEBEDFF), Color(0xFF8FB0FF),
        )
    }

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
