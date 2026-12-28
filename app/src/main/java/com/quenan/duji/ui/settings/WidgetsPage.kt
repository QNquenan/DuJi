package com.quenan.duji.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.springAnimateToPage

internal enum class WidgetPreview(@StringRes val title: Int, val columns: Int, val rows: Int) {
    Calendar(R.string.widget_calendar, 2, 2),
    MiniCalendar(R.string.widget_mini_calendar, 1, 1),
    DayList(R.string.widget_day_list, 4, 2),
    CheckIn(R.string.widget_check_in, 2, 2),
    CheckInList(R.string.widget_check_in, 4, 2),
    Pomodoro(R.string.pomodoro, 2, 2),
    Profile(R.string.people, 1, 2);

    val dimensions = "$columns × $rows"
    val width = span(columns)
    val height = span(rows)

    private fun span(cells: Int) = UiSpacing.widgetCell * cells + UiSpacing.widgetCellGap * (cells - 1)
}

@Composable
internal fun WidgetsPage(onBack: () -> Unit) {
    val pager = rememberPagerState { WidgetPreview.entries.size }
    PageScaffold(
        title = stringResource(R.string.widgets),
        navigationIcon = { BackNavigationIcon(onBack) },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        item(key = "widget_gallery") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WidgetGallery(pager)
                val preview = WidgetPreview.entries[pager.currentPage]
                Text(
                    text = stringResource(preview.title),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = UiSpacing.section),
                )
                Text(
                    text = preview.dimensions,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = UiSpacing.compactGap),
                )
                WidgetPageIndicator(pager)
            }
        }
    }
}

@Composable
private fun WidgetGallery(pager: PagerState) {
    val backdrop = rememberBlurBackdrop()
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val fullWidth = WidgetPreview.DayList.width
    val inset = UiSpacing.cardContent
    BoxWithConstraints(
        Modifier.widthIn(max = fullWidth + inset * 2).fillMaxWidth().aspectRatio(1.08f)
            .squircleClip(UiSpacing.widgetCorner),
    ) {
        Box(Modifier.fillMaxSize().pageBackdrop(backdrop).widgetWallpaper(dark))
        val density = LocalDensity.current
        val scale = ((maxWidth - inset * 2) / fullWidth).coerceIn(0.1f, 1f)
        val previewDensity = remember(density, scale) { Density(density.density * scale, fontScale = 1f) }
        val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
        val blur = remember(density) {
            List(9) { step ->
                val radius = step * density.density
                if (step == 0) null else BlurEffect(radius, radius)
            }
        }
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            flingBehavior = PagerDefaults.flingBehavior(state = pager, snapAnimationSpec = PagerNavigationSpringSpec),
            overscrollEffect = null,
        ) { index ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.graphicsLayer {
                    val offset = pager.currentPage - index + pager.currentPageOffsetFraction
                    val distance = abs(offset).coerceAtMost(1f)
                    cameraDistance = 48f
                    rotationY = -direction * offset * 56f
                    scaleX = 1f - distance * 0.2f
                    scaleY = scaleX
                    val blurProgress = ((distance - 0.12f) / 0.88f).coerceIn(0f, 1f)
                    renderEffect = blur[(blurProgress * blur.lastIndex).roundToInt()]
                }.padding(UiSpacing.inlineGap)) {
                    CompositionLocalProvider(LocalDensity provides previewDensity) {
                        WidgetSample(WidgetPreview.entries[index], backdrop, dark)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPageIndicator(pager: PagerState) {
    val scope = rememberCoroutineScope()
    val step = UiSpacing.widgetPageStep
    val dot = UiSpacing.widgetPageDot
    val colors = MiuixTheme.colorScheme
    Box(contentAlignment = Alignment.CenterStart) {
        Row(Modifier.selectableGroup()) {
            WidgetPreview.entries.forEachIndexed { index, preview ->
                val label = "${stringResource(preview.title)} ${preview.dimensions}"
                Box(
                    Modifier.size(step, 48.dp).semantics { contentDescription = label }
                        .selectable(
                            selected = pager.currentPage == index, role = Role.Tab,
                            interactionSource = null, indication = null,
                            onClick = { scope.launch { pager.springAnimateToPage(index) } },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Spacer(Modifier.size(dot).squircleBackground(colors.onSurface.copy(alpha = 0.2f), dot / 2))
                }
            }
        }
        Spacer(
            Modifier.offset {
                val position = pager.currentPage + pager.currentPageOffsetFraction
                IntOffset((step * position + (step - dot * 3) / 2).roundToPx(), 0)
            }.size(dot * 3, dot).squircleBackground(colors.onSurface, dot / 2),
        )
    }
}

private fun Modifier.widgetWallpaper(dark: Boolean) = drawWithCache {
    val w = size.width
    val h = size.height
    fun tone(color: Color) = if (dark) lerp(color, StatusColors.widgetNight, 0.58f) else color
    val sky = Brush.linearGradient(
        listOf(tone(StatusColors.widgetSky), tone(StatusColors.widgetMist), tone(StatusColors.widgetDusk)),
        end = Offset(w, h * 0.45f),
    )
    val ridge = Path().apply {
        moveTo(0f, h * 0.32f)
        cubicTo(w * 0.42f, h * 0.96f, w * 0.63f, h * 0.28f, w, h * 0.38f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    val violet = Brush.linearGradient(
        listOf(tone(StatusColors.widgetFoam), tone(StatusColors.widgetWave), tone(StatusColors.widgetMist)),
        start = Offset(0f, h * 0.36f), end = Offset(w, h * 0.64f),
    )
    val swell = Path().apply {
        moveTo(0f, h * 0.82f)
        cubicTo(w * 0.28f, h * 0.54f, w * 0.88f, h * 0.87f, w, h * 0.18f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    val ocean = Brush.radialGradient(
        listOf(tone(StatusColors.widgetFoam), tone(StatusColors.widgetSky), tone(StatusColors.widgetSea)),
        center = Offset(w, h * 0.26f), radius = w,
    )
    onDrawBehind {
        drawRect(sky)
        drawPath(ridge, violet)
        drawPath(swell, ocean)
    }
}
