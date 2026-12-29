package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.BuildConfig
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun UpdateVersionCard(dark: Boolean, onChangelog: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    val ink = colors.onSurface
    val surface = lerp(colors.surfaceContainer, colors.primary, if (dark) 0.12f else 0.08f)
    val cardBackdrop = rememberBlurBackdrop()
    val enter = rememberUpdateReveal(520)
    val lift = rememberUpdateReveal(520, 80)
    val version = BuildConfig.VERSION_NAME
    Box(
        modifier.aspectRatio(1f).graphicsLayer {
            alpha = enter.value
            translationY = (1f - enter.value) * 6.dp.toPx()
            scaleX = 0.99f + 0.01f * enter.value
            scaleY = scaleX
        }.squircleClip(UiSpacing.updateCardCorner),
    ) {
        Box(
            Modifier.matchParentSize().pageBackdrop(cardBackdrop)
                .squircleBorder(0.8.dp, ink.copy(alpha = if (dark) 0.10f else 0.06f), UiSpacing.updateCardCorner)
                .versionCardBackground(surface, ink, dark),
        )
        Column(
            Modifier.fillMaxSize().padding(
                horizontal = UiSpacing.updateCardHorizontal,
                vertical = UiSpacing.updateCardVertical,
            ),
        ) {
            VersionHeader(version)
            Spacer(Modifier.weight(1f))
            Column(Modifier.graphicsLayer {
                alpha = lift.value
                translationY = (1f - lift.value) * 8.dp.toPx()
            }) {
                VersionNumber(version, ink)
                currentRelease?.let { VersionSummary(it, ink) }
            }
            Spacer(Modifier.weight(1f))
            VersionFooter(cardBackdrop, dark, onChangelog)
        }
    }
}

@Composable
private fun VersionSummary(release: ChangelogEntry, ink: Color) {
    val color = ink.copy(alpha = 0.42f)
    Row(Modifier.padding(top = UiSpacing.updateDetailGap), verticalAlignment = Alignment.CenterVertically) {
        Text(text = release.date, fontSize = 12.sp, letterSpacing = 0.4.sp, color = color, maxLines = 1)
        Spacer(Modifier.width(UiSpacing.inlineGap))
        Box(Modifier.size(3.dp).squircleBackground(ink.copy(alpha = 0.22f), 1.5.dp))
        Spacer(Modifier.width(UiSpacing.inlineGap))
        Text(
            text = stringResource(R.string.update_item_count, stringArrayResource(release.changes).size),
            fontSize = 12.sp,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun VersionHeader(version: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(UiSpacing.updateIcon).squircleClip(UiSpacing.settingsIconCorner)) {
            Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().scale(1.5f))
        }
        Spacer(Modifier.width(UiSpacing.updateIconGap))
        Column {
            Text(
                text = stringResource(R.string.app_name),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.1).sp,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = version,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun VersionNumber(version: String, ink: Color) {
    Row(
        Modifier.clearAndSetSemantics { contentDescription = version }.layout { measurable, constraints ->
            val line = measurable.measure(Constraints())
            val scale = (constraints.maxWidth.toFloat() / line.width.coerceAtLeast(1)).coerceAtMost(1f)
            layout((line.width * scale).roundToInt(), (line.height * scale).roundToInt()) {
                line.placeWithLayer(0, 0) {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                }
            }
        },
    ) {
        version.forEachIndexed { index, digit ->
            val rise = rememberUpdateReveal(440, 120 + 30 * index)
            Text(
                text = digit.toString(),
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.5).sp,
                color = if (digit == 'v') ink.copy(alpha = 0.5f) else ink,
                modifier = Modifier.alignByBaseline().clipToBounds().graphicsLayer {
                    alpha = rise.value
                    translationY = (1f - rise.value) * 72.dp.toPx()
                },
            )
        }
    }
}

@Composable
private fun VersionFooter(backdrop: Backdrop?, dark: Boolean, onChangelog: () -> Unit) {
    val ink = MiuixTheme.colorScheme.onSurface
    val secondary = MiuixTheme.colorScheme.onSurfaceVariantSummary
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier.updateGlass(backdrop, StatusColors.updateStatusFill(dark), if (dark) 0.45f else 0.55f)
                .padding(horizontal = UiSpacing.updateStatusHorizontal, vertical = UiSpacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(5.dp).squircleBackground(ink.copy(alpha = 0.30f), 2.5.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                text = stringResource(R.string.update_status_none),
                color = ink.copy(alpha = 0.85f),
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                maxLines = 1,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.squircleSurface(Color.Transparent, UiSpacing.itemGap)
                .clickable(role = Role.Button, onClick = onChangelog)
                .padding(horizontal = UiSpacing.itemGap, vertical = UiSpacing.updateDetailGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = stringResource(R.string.update_changelog), color = secondary, fontSize = 13.5.sp, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = remember { MiuixIcons.Symbol.ChevronForward.toImageVector() },
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = secondary,
            )
        }
    }
}

@Composable
private fun rememberUpdateReveal(duration: Int, delayMillis: Int = 0): State<Float> {
    val value = remember { Animatable(0f) }
    LaunchedEffect(value) {
        value.animateTo(1f, tween(duration, delayMillis, FastOutSlowInEasing))
    }
    return value.asState()
}

@Composable
private fun Modifier.versionCardBackground(surface: Color, ink: Color, dark: Boolean): Modifier {
    val grid = remember { Animatable(0f) }
    val sheen = remember { Animatable(0f) }
    LaunchedEffect(grid) {
        grid.animateTo(1f, tween(1000, 100, LinearEasing))
    }
    LaunchedEffect(sheen) {
        sheen.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        while (true) {
            delay(8000)
            sheen.snapTo(0f)
            sheen.animateTo(1f, tween(1200, easing = LinearEasing))
        }
    }
    return drawWithCache {
        val lighting = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.045f else 0.06f),
            0.55f to Color.Transparent,
        )
        val lines = Brush.linearGradient(
            colors = listOf(ink.copy(alpha = if (dark) 0.05f else 0.035f), Color.Transparent),
            start = Offset(size.width, 0f),
            end = Offset(size.width * 0.34f, size.height * 0.92f),
        )
        val left = size.width * 0.46f
        val bottom = size.height * 0.78f
        val step = 20.dp.toPx()
        val stroke = 0.6.dp.toPx()
        val band = Size(size.width * 0.55f, size.height)
        fun highlight(alpha: Float, width: Float) = Brush.horizontalGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = alpha), Color.Transparent),
            endX = width,
        )
        val reflection = highlight(if (dark) 0.06f else 0.10f, band.width)
        val edge = highlight(if (dark) 0.16f else 0.40f, size.width)
        onDrawBehind {
            drawRect(surface)
            drawRect(lighting)
            val progress = grid.value
            fun opacity(position: Float) = ((progress - position * 0.45f) / 0.55f).coerceIn(0f, 1f)
            var x = left
            while (x < size.width) {
                drawLine(lines, Offset(x, 0f), Offset(x, bottom), stroke, alpha = opacity((x - left) / (size.width - left)))
                x += step
            }
            var y = 0f
            while (y < bottom) {
                drawLine(lines, Offset(left, y), Offset(size.width, y), stroke, alpha = opacity(y / bottom))
                y += step
            }
            if (sheen.value < 1f) {
                translate(left = (size.width + 2 * band.width) * sheen.value - band.width) {
                    drawRect(reflection, size = band)
                }
            }
            val top = 0.5.dp.toPx()
            drawLine(edge, Offset(size.width * 0.06f, top), Offset(size.width * 0.94f, top), 0.8.dp.toPx())
        }
    }
}
