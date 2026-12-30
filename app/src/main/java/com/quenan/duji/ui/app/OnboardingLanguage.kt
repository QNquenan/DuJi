package com.quenan.duji.ui

import android.app.LocaleManager
import android.os.LocaleList
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.GlobalVpn
import top.yukonga.miuix.kmp.icon.symbol.NextForward
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val cardCurve = CubicBezierEasing(0.35f, 0.55f, 0.4f, 1f)
private val headerCurve = CubicBezierEasing(0.17f, 0.89f, 0.32f, 1f)
private val enterCurve = CubicBezierEasing(0f, 0f, 0.58f, 1f)
private val rowCurve = CubicBezierEasing(0.4f, 0.8f, 0.74f, 1f)
private val footerFade = Brush.verticalGradient(listOf(Color.Transparent, Color.White))

private val NavTransitionScope.entered get() = (relativeDepth + 1f).coerceIn(0f, 1f)
private val NavTransitionScope.elapsed get() = entered * LanguageMillis
private val NavTransitionScope.pageAlpha get() = portalCurve.transform(elapsed.segment(0f, 430f))
private val NavTransitionScope.growth get() = if (returning) entered else cardCurve.transform(elapsed.segment(0f, 780f))
private val NavTransitionScope.exitOpacity get() = (1f - (1f - entered) * 1.15f).coerceAtLeast(0f)

private class LanguagePositions(val nav: NavTransitionScope) {
    var host: LayoutCoordinates? = null
    var list: LayoutCoordinates? = null
    var rowHeight = 0
    val rowWidth get() = list?.size?.width?.toFloat() ?: 0f

    fun firstCenter(): Offset {
        val parent = host?.takeIf { it.isAttached } ?: return Offset.Unspecified
        val row = list?.takeIf { it.isAttached } ?: return Offset.Unspecified
        return parent.localPositionOf(row, Offset(row.size.width / 2f, rowHeight / 2f))
    }
}

@Composable
internal fun OnboardingLanguage(onBack: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    val chinese = LocalConfiguration.current.locales[0].language == "zh"
    val nav = LocalNavTransitionScope.current
    val positions = remember(nav) { LanguagePositions(nav) }
    val arrow = rememberVectorPainter(remember { MiuixIcons.Symbol.NextForward.toImageVector() })
    val startBottom = onboardingStartBottom()
    val inset = onboardingInset()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val top = if (LocalConfiguration.current.screenHeightDp < 500) statusBar
    else maxOf(UiSpacing.onboardingLanguageTop, statusBar)
    fun select(tag: String) {
        val manager = context.getSystemService(LocaleManager::class.java) ?: return
        val locales = LocaleList.forLanguageTags(tag)
        if (manager.applicationLocales != locales) manager.applicationLocales = locales
    }
    Column(
        Modifier.fillMaxSize().onPlaced { positions.host = it }.languageBackground(positions, startBottom, arrow)
            .horizontalCutoutPadding().padding(top = top),
    ) {
        OnboardingBack(onBack, Modifier.graphicsLayer {
            alpha = if (nav.returning) nav.exitOpacity else portalCurve.transform(nav.elapsed.segment(100f, 200f)) * nav.pageAlpha
        })
        Column(
            Modifier.weight(1f).fillMaxWidth().scrollEndHaptic().overScrollVertical()
                .verticalScroll(rememberScrollState(), overscrollEffect = null).padding(horizontal = inset),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingHeading(
                title = stringResource(R.string.onboarding_language),
                icon = MiuixIcons.Symbol.GlobalVpn,
                iconProgress = { if (nav.returning) 1f else nav.elapsed.segment(0f, 1100f) },
                modifier = Modifier.graphicsLayer {
                    val time = nav.elapsed
                    val travel = if (nav.returning) (1f - nav.entered) * 0.62f
                    else 1f - headerCurve.transform(time.segment(0f, 780f))
                    translationY = nav.layoutSize.height * travel
                    alpha = if (nav.returning) nav.exitOpacity
                    else enterCurve.transform(time.segment(40f, 200f)) * nav.pageAlpha
                },
            )
            Column(Modifier.selectableGroup().onPlaced { positions.list = it }) {
                LanguageChoice(
                    label = "简体中文",
                    selected = chinese,
                    onSelect = { if (nav.growth > 0.8f) select("zh-Hans") },
                    morph = positions,
                    modifier = Modifier.onPlaced { positions.rowHeight = it.size.height }.graphicsLayer {
                        val growth = nav.growth
                        alpha = ((growth - 0.8f) * 5f).coerceIn(0f, 1f) * nav.pageAlpha
                        if (growth < 1f && alpha > 0f) {
                            val target = positions.firstCenter()
                            if (target.isSpecified) {
                                translationX = (nav.layoutSize.width / 2f - target.x) * (1f - growth)
                                translationY = (nav.layoutSize.height - startBottom.toPx() - target.y) * (1f - growth)
                            }
                        }
                    },
                )
                Spacer(Modifier.height(UiSpacing.inlineGap))
                LanguageChoice(
                    label = "English",
                    selected = !chinese,
                    onSelect = { if (nav.elapsed > 83f) select("en") },
                    modifier = Modifier.graphicsLayer {
                        val time = nav.elapsed
                        val back = nav.returning
                        alpha = if (back) nav.exitOpacity else portalCurve.transform(time.segment(83f, 300f)) * nav.pageAlpha
                        scaleX = if (back) 1f else 0.6f + 0.4f * rowCurve.transform(time.segment(83f, 330f))
                        scaleY = scaleX
                        translationY = when {
                            back -> nav.layoutSize.height * 0.62f * (1f - nav.entered)
                            time >= LanguageMillis -> 0f
                            else -> {
                                val origin = nav.layoutSize.height - UiSpacing.onboardingRowOrigin.toPx()
                                val first = positions.firstCenter()
                                if (!first.isSpecified) return@graphicsLayer
                                val distance = origin - first.y - positions.rowHeight / 2f - UiSpacing.inlineGap.toPx()
                                distance * (1f - liftSpring.atMillis(time - 166f))
                            }
                        }
                    }.onboardingBlur(tileMode = TileMode.Decal, radiusPx = 80f) {
                        if (nav.returning || nav.elapsed <= 83f) 0f else 1f - portalCurve.transform(nav.elapsed.segment(83f, 200f))
                    },
                )
            }
            Spacer(Modifier.height(UiSpacing.section))
        }
        Column(Modifier.graphicsLayer {
            val remaining = 1f - nav.elapsed.segment(300f, 280f)
            alpha = if (nav.returning) nav.exitOpacity else (1f - remaining * remaining * remaining * remaining) * nav.pageAlpha
            translationY = if (nav.returning) nav.layoutSize.height * 0.62f * (1f - nav.entered) else 0f
        }) {
            Spacer(Modifier.fillMaxWidth().height(UiSpacing.section).background(footerFade))
            Box(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()) {
                OnboardingButton(onClick = { if (nav.growth >= 1f && nav.relativeDepth <= 0f) onNext() })
            }
        }
    }
}

@Composable
private fun LanguageChoice(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier,
    morph: LanguagePositions? = null,
) {
    val source = if (selected) Modifier.navTransitionSource(
        route = OnboardingStep.Terms,
        sourceKey = label,
        cornerRadius = UiSpacing.onboardingCardCorner,
        containerColor = StatusColors.onboardingCard,
    ) else Modifier
    fun Modifier.followEdge(direction: Float) = if (morph == null) this else graphicsLayer {
        val inset = (morph.rowWidth - UiSpacing.onboardingStartSize.toPx()) / 2
        translationX = direction * inset * (1f - morph.nav.growth)
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = UiSpacing.onboardingRow).then(source)
            .squircleClip(UiSpacing.onboardingCardCorner)
            .drawWithCache {
                val corner = UiSpacing.onboardingCardCorner.toPx()
                val outline = Path().apply { addSquircleRect(size.width, size.height, corner) }
                val rim = cardRim(size)
                val stroke = Stroke(UiSpacing.onboardingRim.toPx())
                onDrawBehind {
                    if (morph != null && morph.nav.growth < 1f) return@onDrawBehind
                    drawPath(outline, StatusColors.onboardingCard)
                    drawPath(outline, rim, style = stroke)
                }
            }
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = UiSpacing.onboardingRowInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f).followEdge(1f), fontSize = 17.sp, color = StatusColors.onboardingText)
        if (selected) {
            Icon(
                imageVector = remember { MiuixIcons.Symbol.Ok.toImageVector() },
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(UiSpacing.onboardingCheck).followEdge(-1f),
            )
        }
    }
}

private fun Density.cardRim(bounds: Size): Brush {
    val center = Offset(bounds.width / 2f, bounds.height / 2f)
    val distance = UiSpacing.onboardingStartSize.toPx() * 0.433f
    val light = Offset(distance, distance)
    return Brush.linearGradient(listOf(Color.White.copy(alpha = 0.2f), Color.White), center - light, center + light)
}

private fun Modifier.languageBackground(
    positions: LanguagePositions,
    startBottom: Dp,
    arrow: Painter,
) = drawWithCache {
    val diameter = UiSpacing.onboardingStartSize.toPx()
    val start = Offset(size.width / 2, size.height - startBottom.toPx())
    val corner = UiSpacing.onboardingCardCorner.toPx()
    val nav = positions.nav
    val outline = Path()
    val stroke = Stroke(UiSpacing.onboardingRim.toPx())
    val rim = cardRim(Size.Zero)
    val tint = ColorFilter.tint(StatusColors.onboardingArrow)
    val iconSize = Size(diameter / 2, diameter / 2)
    onDrawBehind {
        drawRect(onboardingBackground, alpha = nav.entered)
        val growth = nav.growth
        if (growth >= 1f) return@onDrawBehind
        val target = positions.firstCenter()
        if (!target.isSpecified) return@onDrawBehind
        val width = lerp(diameter, positions.rowWidth, growth)
        val height = lerp(diameter, positions.rowHeight.toFloat(), growth)
        val radius = lerp(diameter / 2, corner, growth)
        outline.rewind()
        outline.addSquircleRect(width, height, radius)
        outline.translate(Offset(-width / 2, -height / 2))
        val visibility = if (nav.returning) growth.segment(0f, 0.28f) else 1f - buttonFade(nav.entered)
        val arrowAlpha = if (nav.returning) 1f - visibility else 1f - portalCurve.transform(nav.elapsed.segment(0f, 167f))
        translate(lerp(start.x, target.x, growth), lerp(start.y, target.y, growth)) {
            drawPath(outline, lerp(StatusColors.onboardingGlass, StatusColors.onboardingCard, growth), alpha = visibility)
            drawPath(outline, rim, alpha = visibility, style = stroke)
            if (arrowAlpha > 0f) {
                translate(-diameter / 4, -diameter / 4) {
                    with(arrow) { draw(iconSize, alpha = arrowAlpha * visibility, colorFilter = tint) }
                }
            }
        }
    }
}
