package com.quenan.duji.ui

import android.appwidget.AppWidgetManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import com.quenan.duji.widget.WidgetPreview
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private const val MaxFlipBlurDp = 8
private val FlipOutsets = LayerOutsets(all = (MaxFlipBlurDp * 3).dp)

private fun span(cells: Int) = UiSpacing.widgetCell * cells + UiSpacing.widgetCellGap * (cells - 1)
internal val WidgetPreview.width get() = span(columns)
internal val WidgetPreview.height get() = span(rows)

@Composable
internal fun WidgetsPage(onBack: () -> Unit, onChoose: (WidgetPreview) -> Unit) {
    val context = LocalContext.current
    val canPin = remember(context) { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }
    val pager = rememberPagerState { WidgetPreview.entries.size }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    PageScaffold(
        title = stringResource(R.string.widgets),
        navigationIcon = { BackNavigationIcon(onBack) },
        actions = {
            if (canPin) {
                TopBarIconButton(MiuixIcons.Symbol.Help, stringResource(R.string.widget_how_to_add), { showGuide = true })
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth().background(MiuixTheme.colorScheme.surface)
                    .horizontalCutoutPadding().navigationBarsPadding()
                    .padding(horizontal = UiSpacing.pageHorizontal)
                    .padding(top = UiSpacing.inlineGap, bottom = UiSpacing.cardContent),
                contentAlignment = Alignment.Center,
            ) {
                TextButton(
                    text = stringResource(if (canPin) R.string.widget_pin else R.string.widget_how_to_add),
                    onClick = {
                        val style = WidgetPreview.entries[pager.currentPage]
                        when {
                            !canPin -> showGuide = true
                            style != WidgetPreview.Pomodoro -> onChoose(style)
                            !style.requestPin(context) -> showGuide = true
                        }
                    },
                    modifier = Modifier.widthIn(max = WidgetPreview.DayList.width).fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    textStyle = MiuixTheme.textStyles.button.copy(textAlign = TextAlign.Center),
                )
            }
        },
        topLayer = { backdrop ->
            WidgetGuideDialog(showGuide, backdrop, onDismiss = { showGuide = false })
        },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        item(key = "widget_gallery") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WidgetGallery(pager)
                WidgetPageText(
                    pager = pager,
                    style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.SemiBold),
                    color = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = UiSpacing.inlineGap),
                ) { it.title }
                Text(
                    text = WidgetPreview.entries[pager.currentPage].dimensions,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = UiSpacing.compactGap),
                )
                WidgetPageIndicator(pager)
                WidgetPageText(
                    pager = pager,
                    style = MiuixTheme.textStyles.body1.copy(lineBreak = LineBreak.Heading),
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    modifier = Modifier.padding(top = UiSpacing.inlineGap),
                ) { it.description }
            }
        }
    }
}

@Composable
private fun WidgetPageText(
    pager: PagerState,
    style: TextStyle,
    color: Color,
    modifier: Modifier,
    resource: (WidgetPreview) -> Int,
) {
    Layout(
        modifier = modifier.widthIn(max = WidgetPreview.DayList.width).fillMaxWidth()
            .padding(horizontal = UiSpacing.cardContent),
        content = {
            WidgetPreview.entries.forEach { preview ->
                Text(text = stringResource(resource(preview)), style = style, color = color, textAlign = TextAlign.Center)
            }
        },
    ) { measurables, constraints ->
        // 按当前宽度和字号为最长的文案留位，翻页时只放置当前项，避免列表滚动位置变化。
        val texts = measurables.map { it.measure(constraints) }
        layout(constraints.maxWidth, texts.maxOf { it.height }) {
            texts[pager.currentPage].placeRelative(0, 0)
        }
    }
}

@Composable
internal fun WidgetGuideDialog(show: Boolean, backdrop: Backdrop?, onDismiss: () -> Unit) {
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.widget_add_title),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                val steps = listOf(
                    stringResource(R.string.widget_add_open),
                    stringResource(R.string.widget_add_find, stringResource(R.string.app_name)),
                    stringResource(R.string.widget_add_place),
                )
                steps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = if (index == 0) 0.dp else UiSpacing.itemGap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${index + 1}.",
                            style = MiuixTheme.textStyles.body1.copy(fontFeatureSettings = "tnum"),
                            color = MiuixTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = UiSpacing.inlineGap),
                        )
                        Text(text = step, style = MiuixTheme.textStyles.body1)
                    }
                }
            }
            GlassDialogButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = UiSpacing.cardContent),
                role = GlassDialogButtonRole.Primary,
            ) {
                Text(stringResource(R.string.widget_add_got_it))
            }
        }
    }
}

@Composable
private fun WidgetGallery(pager: PagerState) {
    val fullWidth = WidgetPreview.DayList.width
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val scale = (maxWidth / fullWidth).coerceIn(0.1f, 1f)
        val previewDensity = remember(density, scale) { Density(density.density * scale, fontScale = 1f) }
        val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
        val blur = remember(density) {
            List(MaxFlipBlurDp + 1) { step ->
                val radius = step * density.density
                if (step == 0) null else BlurEffect(radius, radius, TileMode.Decal)
            }
        }
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().height(WidgetPreview.DayList.height * scale + UiSpacing.cardContent * 2),
            flingBehavior = PagerDefaults.flingBehavior(state = pager, snapAnimationSpec = PagerNavigationSpringSpec),
            overscrollEffect = null,
        ) { index ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.graphicsLayer {
                    outsets = FlipOutsets
                    val offset = pager.currentPage - index + pager.currentPageOffsetFraction
                    val distance = abs(offset).coerceAtMost(1f)
                    cameraDistance = 48f
                    rotationY = -direction * offset * 56f
                    scaleX = 1f - distance * 0.2f
                    scaleY = scaleX
                    val blurProgress = ((distance - 0.12f) / 0.88f).coerceIn(0f, 1f)
                    renderEffect = blur[(blurProgress * blur.lastIndex).roundToInt()]
                }) {
                    CompositionLocalProvider(LocalDensity provides previewDensity) {
                        WidgetSample(WidgetPreview.entries[index])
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
            }.size(dot * 3, dot).squircleBackground(colors.primary, dot / 2),
        )
    }
}
