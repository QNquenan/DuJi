package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.quenan.duji.data.day.DayAppearanceEffects
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun Modifier.dayCardGlass(backdrop: Backdrop?, effects: DayAppearanceEffects, color: Color): Modifier {
    if (backdrop == null) return this
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val surface = MiuixTheme.colorScheme.surfaceContainer
    val density = LocalDensity.current.density
    val style = remember(effects.blur, effects.refraction, effects.edge, effects.rim, dark) {
        val base = GlassDefaults.style(dark)
        val refraction = when (effects.refraction) { 0 -> 0f; 1 -> 0.75f; 3 -> 1.25f; 4 -> 1.5f; else -> 1f }
        val edge = when (effects.edge) { 0 -> 0.8f; 2 -> 1.2f; 3 -> 1.5f; else -> 1f }
        base.copy(
            blend = base.blend.copy(amount = 0f, darker = 0f, brightness = 0f, saturation = 1f),
            inner = base.inner.copy(tintStrength = 0f, colorMix = 0f, colorWhite = 1f, colorPow = 1f, bottom = 0f, alpha = 1f),
            edge = base.edge.copy(width = base.edge.width * edge,
                thickness = base.edge.thickness * refraction, reflectOffset = base.edge.reflectOffset * refraction),
            refract = base.refract.copy(ior = if (refraction == 0f) 1f else base.refract.ior),
            reflect = base.reflect.copy(strength = base.reflect.strength * refraction),
            light = base.light.copy(intensity = if (effects.rim) 0.8f else 0f,
                oppositeIntensity = if (effects.rim) 0.45f else 0f, angleRange = 1.78f),
            background = base.background.copy(saturation = 1f, brightness = 0f, burn = 1f, unShade = 0f),
            blur = base.blur.copy(small = effects.blur, big = 0f),
        )
    }
    val material = remember(effects, surface, color, density, dark) {
        val opacity = (effects.opacity * if (dark) 0.8f else 1f).let { (it - 0.15f).coerceIn(0f, 1f) }
        GlassMaterial(
            blurRadius = (effects.blur / density).dp,
            first = GlassColorLayer(if (color.alpha == 0f) Color.Transparent else surface.copy(alpha = opacity),
                GlassColorBlendMode.SrcOver),
            second = GlassColorLayer(color.copy(alpha = color.alpha * effects.tint), GlassColorBlendMode.SrcOver),
        )
    }
    return glass(backdrop, GlassShape(UiSpacing.dayDetailCorner), style = style, material = material)
}
