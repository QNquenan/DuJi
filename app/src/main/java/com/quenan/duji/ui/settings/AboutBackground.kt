package com.quenan.duji.ui

import android.graphics.RuntimeShader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.cos
import kotlin.math.sin

internal class AboutMaterial(private val background: LayerBackdrop?, dark: Boolean) {
    private val cardColors = BlurColors(
        if (dark) listOf(
            BlendColorEntry(StatusColors.aboutDarkCard[0], BlurBlendMode.Luminosity),
            BlendColorEntry(StatusColors.aboutDarkCard[1], BlurBlendMode.PlusDarker),
        ) else listOf(
            BlendColorEntry(StatusColors.aboutLightCard[0], BlurBlendMode.Overlay),
            BlendColorEntry(StatusColors.aboutLightCard[1], BlurBlendMode.HardLight),
        ),
    )

    val name = if (background == null) Modifier else {
        val colors = if (dark) StatusColors.aboutDarkName else StatusColors.aboutLightName
        Modifier.textureBlur(
            backdrop = background,
            shape = GlassShape(UiSpacing.cardContent),
            blurRadius = 150f,
            colors = BlurColors(listOf(
                BlendColorEntry(colors[0], if (dark) BlurBlendMode.ColorDodge else BlurBlendMode.ColorBurn),
                BlendColorEntry(colors[1], BlurBlendMode.LinearLight),
                BlendColorEntry(colors[2], BlurBlendMode.Lab),
            )),
            contentBlendMode = BlendMode.DstIn,
        )
    }

    @Composable
    fun card(top: Dp = UiSpacing.updateCardCorner, bottom: Dp = UiSpacing.updateCardCorner): Modifier {
        if (background == null) {
            return Modifier.squircleSurface(MiuixTheme.colorScheme.surfaceContainer, top, top, bottom, bottom)
        }
        return Modifier.textureBlur(
            backdrop = background,
            shape = remember(top, bottom) { GlassShape(top, top, bottom, bottom) },
            blurRadius = 60f,
            colors = cardColors,
        )
    }
}

@Composable
internal fun AboutBackground(backdrop: LayerBackdrop?, dark: Boolean, wide: Boolean, progress: () -> Float) {
    if (backdrop == null) return
    val nav = LocalNavTransitionScope.current
    val active by remember(nav, progress) {
        computedStateOf { !nav.isRunning && nav.relativeDepth == 0f && progress() < 1f }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val palette = remember(dark, wide) { StatusColors.aboutGradient(dark, wide) }
    val stage = remember { Animatable(0f) }
    var seconds by remember { mutableFloatStateOf(0f) }
    if (active) {
        LaunchedEffect(lifecycle, dark, wide) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    val interval = if (wide) 3500L else if (dark) 4000L else 2500L
                    while (isActive) {
                        delay(interval)
                        stage.animateTo(stage.value.toInt() + 1f, spring(dampingRatio = 0.9f, stiffness = 35f))
                    }
                }
                val start = withFrameNanos { it }
                val offset = seconds
                while (isActive) {
                    withFrameNanos { seconds = offset + (it - start) / 1_000_000_000f }
                }
            }
        }
    }

    val surface = MiuixTheme.colorScheme.surface
    val shader = remember { RuntimeShader(AboutGradientShader) }
    val brush = remember(shader) { ShaderBrush(shader) }
    Spacer(
        Modifier.fillMaxSize().layerBackdrop(backdrop).drawWithCache {
            val travel = if (dark && !wide) 0.4f else 0.2f
            val points = FloatArray(8)
            val colors = FloatArray(16)
            val phases = intArrayOf(0, 4, 0, 8)
            val span = if (size.width > size.height) size.width / size.height else 0.8f
            shader.setFloatUniform("viewport", size.width, size.height, span)
            shader.setFloatUniform("light", if (dark) 0f else 0.1f)
            shader.setFloatUniform("desaturate", if (!dark) 0.2f else if (wide) 0f else 0.17f)
            onDrawBehind {
                drawRect(surface)
                val opacity = 1f - progress()
                if (opacity <= 0f) return@onDrawBehind
                val t = seconds
                val position = stage.value.coerceAtLeast(0f)
                val step = position.toInt()
                val mix = position - step
                for (i in 0..3) {
                    val x = if (i < 2) 0.8f else 0.2f
                    val y = if (i == 1 || i == 2) 0.9f else 0.2f
                    points[i * 2] = x + travel * sin(t + y)
                    points[i * 2 + 1] = y + travel * cos(t + points[i * 2])
                    val a = palette[phases[step % 4] + i]
                    val b = palette[phases[(step + 1) % 4] + i]
                    colors[i * 4] = a.red + mix * (b.red - a.red)
                    colors[i * 4 + 1] = a.green + mix * (b.green - a.green)
                    colors[i * 4 + 2] = a.blue + mix * (b.blue - a.blue)
                    colors[i * 4 + 3] = a.alpha + mix * (b.alpha - a.alpha)
                }
                shader.setFloatUniform("centers", points)
                shader.setFloatUniform("tints", colors)
                shader.setFloatUniform("time", t)
                drawRect(brush, alpha = opacity)
            }
        },
    )
}

private const val AboutGradientShader = """
    uniform float3 viewport;
    uniform float2 centers[4];
    uniform float4 tints[4];
    uniform float time;
    uniform float desaturate;
    uniform float light;

    float grain(float2 p) {
        return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715))));
    }

    float wash(float2 p) {
        float2 cell = floor(p);
        float2 f = smoothstep(float2(0.0), float2(1.0), fract(p));
        float a = mix(grain(cell), grain(cell + float2(1, 0)), f.x);
        float b = mix(grain(cell + float2(0, 1)), grain(cell + float2(1, 1)), f.x);
        return smoothstep(0.0, 1.0, mix(a, b, f.y));
    }

    half4 main(float2 pixel) {
        float2 uv = pixel / viewport.xy;
        float2 p = float2(uv.x, 0.5 + (0.4 - uv.y) / viewport.z);
        float4 result = float4(0.0);
        for (int i = 0; i < 4; ++i) {
            float weight = 1.0 - smoothstep(0.0, 1.0, length(p - centers[i]));
            float4 tint = tints[i];
            result = mix(result, float4(tint.rgb * tint.a, tint.a), weight);
        }
        float amount = wash(float2(uv.x, 1.0 - uv.y) * 1.5 - time);
        float3 rgb = result.rgb / max(result.a, 0.00001);
        float peak = max(rgb.r, max(rgb.g, rgb.b));
        float dither = (grain(pixel) - 0.5) * 0.039216;
        rgb = mix(rgb, float3(peak), amount * desaturate) + amount * light + dither;
        float alpha = clamp(result.a + dither, 0.0, 1.0);
        return half4(clamp(rgb, 0.0, 1.0) * alpha, alpha);
    }
"""
