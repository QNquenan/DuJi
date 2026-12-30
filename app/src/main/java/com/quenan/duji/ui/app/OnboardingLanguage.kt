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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val cardCurve = CubicBezierEasing(0.35f, 0.55f, 0.4f, 1f)
private val headerCurve = CubicBezierEasing(0.17f, 0.89f, 0.32f, 1f)
private val rowCurve = CubicBezierEasing(0.4f, 0.8f, 0.74f, 1f)
private val footerFade = Brush.verticalGradient(listOf(Color.Transparent, Color.White))

private val NavTransitionScope.entered get() = (relativeDepth + 1f).coerceIn(0f, 1f)
private val NavTransitionScope.elapsed get() = entered * LanguageMillis
private val NavTransitionScope.growth get() = if (returning) entered else cardCurve.transform(elapsed.segment(0f, 780f))
private val NavTransitionScope.exitOpacity get() = (1f - (1f - entered) * 1.15f).coerceAtLeast(0f)

private class LanguagePositions {
    var host: LayoutCoordinates? = null
    var first: LayoutCoordinates? = null
    fun firstBottom(): Float {
        val parent = host?.takeIf { it.isAttached } ?: return 0f
        val row = first?.takeIf { it.isAttached } ?: return 0f
        return parent.localPositionOf(row, Offset.Zero).y + row.size.height
    }
}

@Composable
internal fun OnboardingLanguage(onBack: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    val chinese = LocalConfiguration.current.locales[0].language == "zh"
    val nav = LocalNavTransitionScope.current
    val positions = remember { LanguagePositions() }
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
        Modifier.fillMaxSize().onPlaced { positions.host = it }.languageBackground(nav, positions, onboardingStartBottom())
            .horizontalCutoutPadding().padding(top = top),
    ) {
        OnboardingBack(onBack, Modifier.graphicsLayer {
            alpha = if (nav.returning) nav.exitOpacity else portalCurve.transform(nav.elapsed.segment(100f, 200f))
        })
        Column(
            Modifier.weight(1f).fillMaxWidth().scrollEndHaptic().overScrollVertical()
                .verticalScroll(rememberScrollState(), overscrollEffect = null).padding(horizontal = inset),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingHeading(
                title = stringResource(R.string.onboarding_language),
                icon = MiuixIcons.Symbol.GlobalVpn,
                modifier = Modifier.graphicsLayer {
                    val time = nav.elapsed
                    val travel = if (nav.returning) (1f - nav.entered) * 0.62f
                    else 1f - headerCurve.transform(time.segment(0f, 780f))
                    translationY = nav.layoutSize.height * travel
                    alpha = if (nav.returning) nav.exitOpacity
                    else time.segment(40f, 200f) * portalCurve.transform(time.segment(0f, 430f))
                },
            )
            Column(Modifier.selectableGroup()) {
                LanguageChoice(
                    label = "简体中文",
                    selected = chinese,
                    onSelect = { if (nav.growth > 0.8f) select("zh-Hans") },
                    modifier = Modifier.onPlaced { positions.first = it }.graphicsLayer {
                        alpha = ((nav.growth - 0.8f) * 5f).coerceIn(0f, 1f)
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
                        alpha = if (back) nav.exitOpacity else portalCurve.transform(time.segment(83f, 300f))
                        scaleX = if (back) 1f else 0.6f + 0.4f * rowCurve.transform(time.segment(83f, 330f))
                        scaleY = scaleX
                        translationY = when {
                            back -> nav.layoutSize.height * 0.62f * (1f - nav.entered)
                            time >= LanguageMillis -> 0f
                            else -> {
                                val origin = nav.layoutSize.height - UiSpacing.onboardingRowOrigin.toPx()
                                val distance = origin - positions.firstBottom() - UiSpacing.inlineGap.toPx()
                                distance * (1f - liftSpring.atMillis(time - 166f))
                            }
                        }
                    }.onboardingBlur {
                        if (nav.returning) 0f else 1f - portalCurve.transform(nav.elapsed.segment(83f, 200f))
                    },
                )
            }
            Spacer(Modifier.height(UiSpacing.section))
        }
        Column(Modifier.graphicsLayer {
            val remaining = 1f - nav.elapsed.segment(300f, 280f)
            alpha = if (nav.returning) nav.exitOpacity else 1f - remaining * remaining * remaining * remaining
            translationY = if (nav.returning) nav.layoutSize.height * 0.62f * (1f - nav.entered) else 0f
        }) {
            Spacer(Modifier.fillMaxWidth().height(UiSpacing.section).background(footerFade))
            Box(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()) {
                OnboardingButton(onClick = { if (nav.elapsed >= 580f && nav.relativeDepth <= 0f) onNext() })
            }
        }
    }
}

@Composable
private fun LanguageChoice(label: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier) {
    val source = if (selected) Modifier.navTransitionSource(
        route = OnboardingStep.Terms,
        sourceKey = label,
        cornerRadius = UiSpacing.onboardingCardCorner,
        containerColor = StatusColors.onboardingCard,
    ) else Modifier
    Row(
        modifier.fillMaxWidth().heightIn(min = UiSpacing.onboardingRow).then(source)
            .squircleSurface(StatusColors.onboardingCard, UiSpacing.onboardingCardCorner)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = UiSpacing.onboardingRowInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), fontSize = 17.sp, color = StatusColors.onboardingText)
        if (selected) {
            Icon(
                imageVector = remember { MiuixIcons.Symbol.Ok.toImageVector() },
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(UiSpacing.cardFeatureIcon),
            )
        }
    }
}

private fun Modifier.languageBackground(
    nav: NavTransitionScope,
    positions: LanguagePositions,
    startBottom: Dp,
) = drawWithCache {
    val diameter = UiSpacing.onboardingStartSize.toPx()
    val start = Offset(size.width / 2, size.height - startBottom.toPx())
    val corner = UiSpacing.onboardingCardCorner.toPx()
    val shape = GlassShape(UiSpacing.onboardingCardCorner)
    onDrawBehind {
        val progress = nav.entered
        drawRect(onboardingBackground, alpha = progress)
        val growth = nav.growth
        if (growth >= 1f) return@onDrawBehind
        val host = positions.host?.takeIf { it.isAttached } ?: return@onDrawBehind
        val row = positions.first?.takeIf { it.isAttached } ?: return@onDrawBehind
        val target = host.localPositionOf(row, Offset.Zero)
        val width = lerp(diameter, row.size.width.toFloat(), growth)
        val height = lerp(diameter, row.size.height.toFloat(), growth)
        val radius = lerp(diameter / 2, corner, growth)
        val outline = shape.createOutline(Size(width, height), radius, radius, radius, radius, layoutDirection)
        translate(
            lerp(start.x - diameter / 2, target.x, growth),
            lerp(start.y - diameter / 2, target.y, growth),
        ) {
            val fade = ((1f - growth) * 5f).coerceIn(0f, 1f) *
                if (nav.returning) growth.segment(0f, 0.28f) else 1f
            drawOutline(outline, lerp(StatusColors.onboardingGlass, StatusColors.onboardingCard, growth), alpha = fade)
        }
    }
}
