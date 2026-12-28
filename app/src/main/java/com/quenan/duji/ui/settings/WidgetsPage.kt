package com.quenan.duji.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private const val MaxFlipBlurDp = 8
private val FlipOutsets = LayerOutsets(all = (MaxFlipBlurDp * 3).dp)

internal enum class WidgetPreview(@StringRes val title: Int, val columns: Int, val rows: Int) {
    Calendar(R.string.widget_calendar, 2, 2),
    MiniCalendar(R.string.widget_mini_calendar, 1, 1),
    DayList(R.string.widget_day_list, 4, 2),
    CheckIn(R.string.widget_check_in, 2, 2),
    CheckInDetail(R.string.widget_check_in, 4, 2),
    Pomodoro(R.string.pomodoro, 4, 2),
    Profile(R.string.people, 2, 1);

    val dimensions = "$columns × $rows"
    val width = span(columns)
    val height = span(rows)

    private fun span(cells: Int) = UiSpacing.widgetCell * cells + UiSpacing.widgetCellGap * (cells - 1)
}

private val overviewRows = listOf(
    listOf(WidgetPreview.Calendar, WidgetPreview.MiniCalendar, WidgetPreview.DayList),
    listOf(WidgetPreview.CheckIn, WidgetPreview.CheckInDetail),
    listOf(WidgetPreview.Pomodoro, WidgetPreview.Profile),
)

@Composable
internal fun WidgetsPage(onBack: () -> Unit) {
    val pager = rememberPagerState { WidgetPreview.entries.size }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selectPreview: (Int) -> Unit = { index ->
        scope.launch {
            if (listState.canScrollBackward) {
                pager.requestScrollToPage(index)
                listState.animateScrollToItem(0)
            } else {
                pager.springAnimateToPage(index)
            }
        }
    }
    PageScaffold(
        title = stringResource(R.string.widgets),
        navigationIcon = { BackNavigationIcon(onBack) },
        listState = listState,
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        item(key = "widget_gallery") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WidgetGallery(pager)
                val preview = WidgetPreview.entries[pager.currentPage]
                Text(
                    text = stringResource(preview.title),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = UiSpacing.inlineGap),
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
        overviewRows.forEach { row ->
            item(key = "widget_row_${row.first().name}", contentType = "widget_row") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
                        .padding(bottom = UiSpacing.cardGap),
                ) {
                    row.forEachIndexed { index, preview ->
                        if (index > 0) Spacer(Modifier.width(UiSpacing.cardGap))
                        WidgetThumbnail(
                            preview = preview,
                            selected = pager.currentPage == preview.ordinal,
                            onClick = { selectPreview(preview.ordinal) },
                            modifier = Modifier.weight(if (preview.columns == 4) 1.6f else 1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetThumbnail(preview: WidgetPreview, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MiuixTheme.colorScheme
    val corner = GlassCardDefaults.CornerRadius
    val background = if (selected) colors.primary.copy(alpha = 0.09f).compositeOver(colors.surfaceContainer)
        else colors.surfaceContainer
    val title = stringResource(preview.title)
    Box(
        modifier.squircleBackground(background, corner)
            .then(if (selected) Modifier.squircleBorder(UiSpacing.widgetSelectionBorder, colors.primary, corner) else Modifier),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(UiSpacing.inlineGap).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(
                Modifier.fillMaxWidth().height(UiSpacing.widgetThumbnailHeight),
                contentAlignment = Alignment.Center,
            ) {
                val scale = minOf(maxWidth / preview.width, maxHeight / preview.height, 0.7f)
                val density = LocalDensity.current.density
                val thumbnailDensity = remember(density, scale) { Density(density * scale, fontScale = 1f) }
                CompositionLocalProvider(LocalDensity provides thumbnailDensity) {
                    WidgetSample(preview)
                }
            }
            Text(
                text = title,
                color = if (selected) colors.primary else colors.onSurface,
                modifier = Modifier.padding(top = UiSpacing.inlineGap),
                fontWeight = FontWeight.SemiBold,
                autoSize = TextAutoSize.StepBased(10.sp, 14.sp, 1.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = preview.dimensions, fontSize = 11.sp, color = colors.onSurfaceVariantSummary, maxLines = 1)
        }
        Spacer(
            Modifier.matchParentSize().squircleSurface(Color.Transparent, corner)
                .semantics { contentDescription = "$title ${preview.dimensions}" }
                .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        )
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
