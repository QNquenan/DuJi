package com.quenan.duji.ui

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope

@Composable
internal fun OnboardingArtwork(
    backdrop: LayerBackdrop?,
    welcome: Boolean,
    finishing: Boolean,
    center: Float,
    startBottom: Dp,
    intro: () -> Float,
) {
    val nav = LocalNavTransitionScope.current
    val title = stringResource(R.string.app_name)
    val bitmap = ImageBitmap.imageResource(R.drawable.onboarding_wordmark).asAndroidBitmap()
    val field = remember { RuntimeShader(LightField) }
    val glow = remember { RuntimeShader(WelcomeLight) }
    val mark = remember(bitmap) {
        RuntimeShader(GlassLettering).apply {
            val mask = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            mask.setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
            setInputBuffer("mask", mask)
            setFloatUniform("pixels", bitmap.width.toFloat(), bitmap.height.toFloat())
        }
    }
    val glowBrush = remember(glow) { ShaderBrush(glow) }
    val markBrush = remember(mark) { ShaderBrush(mark) }
    val markWidth = if (LocalConfiguration.current.screenWidthDp >= 600) {
        UiSpacing.onboardingMarkWide
    } else UiSpacing.onboardingMarkWidth
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var seconds by remember { mutableFloatStateOf(0f) }
    if (!finishing) {
        LaunchedEffect(lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val start = withFrameNanos { it }
                val offset = seconds
                while (isActive) withFrameNanos { seconds = offset + (it - start) / 1_000_000_000f }
            }
        }
    }

    Spacer(
        Modifier.fillMaxSize().semantics { contentDescription = title }.pageBackdrop(backdrop).drawWithCache {
            val screen = size
            val low = IntSize(
                (size.width * 0.3f).roundToInt().coerceAtLeast(1),
                (size.height * 0.3f).roundToInt().coerceAtLeast(1),
            )
            val background = obtainGraphicsLayer().apply { compositingStrategy = CompositingStrategy.Offscreen }
            val lettering = obtainGraphicsLayer()
            val blurSteps = arrayOfNulls<RenderEffect>(21)
            val markSize = Size(markWidth.toPx(), markWidth.toPx() * bitmap.height / bitmap.width)
            val lightCenters = FloatArray(16)
            val lightColors = FloatArray(24)
            field.setFloatUniform("screen", screen.width, screen.height)
            glow.setFloatUniform("resolution", low.width.toFloat(), low.height.toFloat())
            glow.setFloatUniform("diameter", UiSpacing.onboardingStartSize.toPx() * low.height / screen.height)
            mark.setFloatUniform("screen", screen.width, screen.height)
            onDrawBehind {
                val depth = if (welcome) nav.relativeDepth.coerceIn(0f, 1f) else 0f
                if (depth == 1f) return@onDrawBehind
                val ms = intro()
                val time = seconds
                val enter = markSpring.atMillis(ms - 300f).coerceAtMost(1f)
                field.updateLights(time, depth, lightCenters, lightColors)
                field.setFloatUniform("reveal", ms.quadOut(120f, 1000f), ms.quadOut(120f, 850f), 0.4425f + 0.0575f * enter)
                glow.setInputShader("field", field)
                val buttonAlpha = if (welcome) buttonSpring.atMillis(ms - 700f) * nav.buttonVisibility() else 0f
                val buttonY = 1f - (startBottom - nav.buttonDrop()).toPx() / screen.height
                glow.setFloatUniform("button", buttonY, buttonAlpha)
                glow.setFloatUniform("wave", ms.quadOut(150f, 2000f) * 1.2f, ms.quadOut(150f, 1800f) * 0.8f)
                glow.setFloatUniform("tint", lightColors[0], lightColors[1], lightColors[2])
                background.record(size = low) { drawRect(glowBrush) }
                scale(screen.width / low.width, screen.height / low.height, Offset.Zero) { drawLayer(background) }

                val back = welcome && nav.returning && depth > 0f
                val elapsed = depth * LanguageMillis
                val returnTime = (1f - depth) * LanguageBackMillis
                val fade = if (back) 1f - portalCurve.transform(returnTime.segment(90f, 280f))
                else portalCurve.transform(elapsed.segment(83f, 280f))
                val opacity = enter * (1f - fade)
                if (opacity < 0.001f) return@onDrawBehind
                val zoom = if (back) 1f - portalCurve.transform(returnTime.segment(90f, 330f))
                else portalCurve.transform(elapsed.segment(233f, 330f))
                val lift = if (back) 1f - liftSpring.atMillis(returnTime - 90f) / returnLiftEnd
                else liftSpring.atMillis(elapsed - 83f)
                val y = screen.height * (center + (1f - enter) * 234f / 2608f) - 199.dp.toPx() * lift
                val bounds = markSize * (0.848f + 0.152f * enter + 0.1f * zoom)
                val origin = Offset((screen.width - bounds.width) / 2, y - bounds.height / 2)
                mark.setInputShader("field", field)
                mark.setFloatUniform("bounds", origin.x, origin.y, bounds.width, bounds.height)
                mark.setFloatUniform("opacity", opacity)
                val blur = if (back) 1f - portalCurve.transform(returnTime.segment(90f, 250f))
                else portalCurve.transform(elapsed.segment(167f, 250f))
                val step = (blur * blurSteps.lastIndex).roundToInt()
                if (step == 0) {
                    drawRect(markBrush, origin, bounds)
                } else {
                    val radius = 80f * step / blurSteps.lastIndex
                    lettering.renderEffect = blurSteps[step] ?: BlurEffect(null, radius, radius, TileMode.Decal)
                        .also { blurSteps[step] = it }
                    val pad = 160
                    val left = origin.x - pad
                    val top = origin.y - pad
                    val area = IntSize(bounds.width.roundToInt() + 2 * pad, bounds.height.roundToInt() + 2 * pad)
                    lettering.record(size = area) {
                        translate(-left, -top) { drawRect(markBrush, origin, bounds) }
                    }
                    translate(left, top) { drawLayer(lettering) }
                }
            }
        },
    )
}

private fun Float.quadOut(start: Float, duration: Float): Float {
    val remaining = 1f - segment(start, duration)
    return 1f - remaining * remaining
}

private fun RuntimeShader.updateLights(time: Float, fade: Float, centers: FloatArray, colors: FloatArray) {
    for (i in 0..7) {
        val phase = i * 2.4f
        centers[2 * i] = 0.5f + 0.27f * sin(phase + time * 0.48f)
        centers[2 * i + 1] = if (i < 4) 0.185f + 0.198f * cos(phase + time * 0.62f)
        else 0.779f + 0.09f * cos(phase + time * 0.62f)
        val palette = if (i % 4 == 3) StatusColors.onboardingHighlight else StatusColors.onboardingGlow
        val stage = (time / 3f - 1f - (i * 0.37f % 0.7f)).coerceAtLeast(0f)
        val index = stage.toInt()
        val from = palette[index % palette.size]
        val to = palette[(index + 1) % palette.size]
        val mix = stage - index
        fun channel(a: Float, b: Float) = (a + (b - a) * mix) * (1f - fade) + 0.969f * fade
        colors[3 * i] = channel(from.red, to.red)
        colors[3 * i + 1] = channel(from.green, to.green)
        colors[3 * i + 2] = channel(from.blue, to.blue)
    }
    setFloatUniform("centers", centers)
    setFloatUniform("colors", colors)
}

// 流光与字标在相同的归一化坐标采样，屏幕边光和按钮投影只参与背景合成。
private const val LightField = """
    uniform float2 screen;
    uniform float2 centers[8];
    uniform float3 colors[8];
    uniform float3 reveal;

    half4 main(float2 uv) {
        float2 p = uv + 0.065 * sin(uv.yx * 6.28 + centers[0] * 4.0);
        float3 light = float3(0.949, 0.961, 0.984);
        for (int i = 0; i < 8; ++i) {
            float falloff = smoothstep(0.0, 0.5, distance(p, centers[i]));
            light = mix(colors[i], light, falloff);
        }
        float2 origin = float2(0.5, reveal.z);
        float2 extent = screen * float2(1.0, 0.95);
        float radius = length((1.0 - origin) * extent);
        float distanceFromCenter = length((uv - origin) * extent);
        float feather = length(screen) * 0.225;
        float start = mix(-0.5 * feather, radius, reveal.x);
        float alpha = (1.0 - smoothstep(start, start + feather, distanceFromCenter)) * reveal.y;
        return half4(light * alpha, 1.0);
    }
"""

private const val WelcomeLight = """
    uniform shader field;
    uniform float2 resolution;
    uniform float2 wave;
    uniform float2 button;
    uniform float diameter;
    uniform float3 tint;

    half4 main(float2 pixel) {
        float2 uv = pixel / resolution;
        float3 base = field.eval(uv).rgb;
        float2 delta = (pixel - 0.5 * resolution) * float2(1.0, 0.95);
        float ring = (length(delta) - wave.x * length(resolution * float2(0.5, 0.475))) / 60.0;
        float halo = wave.y * exp(-ring * ring);
        float2 edge = min(pixel, resolution - pixel);
        float rim = exp(-0.03 * min(edge.x, edge.y)) * smoothstep(0.2, 0.75, base.g);
        float3 rgb = mix(base, float3(1.0), max(rim, halo));
        if (button.y > 0.0) {
            float2 v = pixel - float2(resolution.x * 0.5, resolution.y * button.x);
            float outside = smoothstep(-1.0, 1.0, length(v) - diameter * 0.5);
            float2 d = v / diameter - float2(0.3);
            float bias = clamp(0.5 + dot(d, float2(0.707107)), 0.0, 1.0);
            float strength = button.y * outside / (1.0 + bias);
            float shadow = max(length(d) - 0.427, 0.0) / (0.057 * (1.0 + 9.0 * bias));
            float caustic = max(length(d) - 0.14, 0.0) / (0.09 * (1.0 + 3.0 * bias));
            rgb = mix(rgb, tint, 0.5 * strength * exp(-shadow));
            rgb = mix(rgb, float3(1.0), strength * exp(-caustic));
        }
        return half4(rgb, 1.0);
    }
"""

// 字标纹理 R 存字形覆盖率，G 存到轮廓的距离（26 个纹素为 1），两者均为线性数据。
private const val GlassLettering = """
    uniform shader field;
    uniform shader mask;
    uniform float2 pixels;
    uniform float2 screen;
    uniform float4 bounds;
    uniform float opacity;

    half4 main(float2 p) {
        float2 q = (p - bounds.xy) * pixels / bounds.zw;
        float2 glyph = mask.eval(q).rg;
        if (glyph.x <= 0.0) return half4(0.0);
        float3 rgb = field.eval(p / screen).rgb;
        float luminance = dot(rgb, float3(0.2126, 0.7152, 0.0722));
        rgb = mix(rgb, clamp(rgb + (64.0 / 255.0 - luminance), 0.0, 1.0), 0.52);
        rgb += 0.18 * min(rgb, 1.0 - rgb);
        rgb = min(float3(1.0), rgb + (77.0 / 255.0 * 0.75 + 0.20));

        float2 dx = float2(1.0, 0.0);
        float2 dy = dx.yx;
        float2 gradient = float2(mask.eval(q + dx).g - mask.eval(q - dx).g,
                                 mask.eval(q + dy).g - mask.eval(q - dy).g);
        float2 normal = gradient / max(length(gradient), 0.0001);
        float alpha = glyph.x * opacity;
        float edge = alpha * (1.0 - smoothstep(0.0, 0.1016, glyph.y));
        float top = edge * max(0.0, dot(normal, normalize(float2(-1.0, -2.0))));
        float bottom = edge * max(0.0, dot(normal, normalize(float2(1.0, 1.0))));
        float glint = top + bottom - top * bottom;
        return half4(mix(rgb * alpha, float3(1.0), glint), alpha + (1.0 - alpha) * glint);
    }
"""
