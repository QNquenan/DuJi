package com.quenan.duji.ui

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassStyles
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun UpdatesPage(flip: ChangelogFlip, onBack: () -> Unit, onChangelog: () -> Unit) {
    UpdatePageTheme { dark ->
        UpdateFlipBackground(flip, dark) { cardModifier ->
            UpdateContent(dark, onBack, onChangelog, cardModifier)
        }
    }
}

@Composable
internal fun UpdatePageTheme(content: @Composable (Boolean) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val styles = MiuixTheme.textStyles
    val settings = LocalAppSettings.current
    val dark = colors.background.luminance() < 0.5f
    val keepSurface = dark || settings.monetEnabled || settings.themeColor != null
    MiuixTheme(
        colors = if (keepSurface) colors else colors.copy(surface = StatusColors.updateLightSurface),
        textStyles = styles.copy(
            title1 = styles.title1.copy(fontSize = 30.sp),
            title3 = styles.title3.copy(fontSize = 19.sp),
        ),
    ) {
        content(dark)
    }
}

@Composable
internal fun UpdateBackButton(onBack: () -> Unit) {
    BackNavigationIcon(
        modifier = Modifier.padding(start = UiSpacing.updateBarInset).size(UiSpacing.updateBarButton),
        iconModifier = Modifier.requiredSize(25.dp).offset(x = -UiSpacing.updateBarInset),
        onClick = onBack,
    )
}

@Composable
private fun UpdateContent(dark: Boolean, onBack: () -> Unit, onChangelog: () -> Unit, cardModifier: Modifier) {
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val margin = if (wide) UiSpacing.updateWideHorizontal else UiSpacing.updatePageHorizontal
    val topGap = if (wide) UiSpacing.section else UiSpacing.cardGap
    val backdrop = rememberBlurBackdrop()
    val release = currentRelease
    val changes = release?.let { stringArrayResource(it.changes) }
    val anchor = rememberGlassPopupAnchor()
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val showStore = remember {
        val brands = setOf("oppo", "oneplus", "realme", "vivo", "iqoo", "huawei")
        Build.BRAND.lowercase() in brands || Build.MANUFACTURER.lowercase() in brands
    }
    PageScaffold(
        title = stringResource(R.string.updates),
        backdrop = backdrop,
        topBarContentModifier = Modifier.padding(horizontal = UiSpacing.updateBarInset),
        navigationIcon = { UpdateBackButton(onBack) },
        actions = {
            TopBarIconButton(
                icon = MiuixIcons.Symbol.More,
                contentDescription = stringResource(R.string.more),
                onClick = { menuOpen = true },
                modifier = Modifier.padding(end = UiSpacing.updateBarInset).size(UiSpacing.updateBarButton)
                    .glassPopupAnchor(anchor, cornerRadius = UiSpacing.updateBarButton / 2, floating = true),
                iconModifier = Modifier.requiredSize(23.dp).glassPopupAnchorContent(anchor),
            )
        },
        topLayer = { scene ->
            GlassIconDropdownMenu(
                show = menuOpen,
                onDismissRequest = { menuOpen = false },
                anchor = anchor,
                backdrop = scene,
                sizing = GlassPopupSizing(minWidth = UiSpacing.updateMenuWidth, maxWidth = UiSpacing.updateMenuWidth),
                anchorContent = {
                    Icon(
                        imageVector = remember { MiuixIcons.Symbol.More.toImageVector() },
                        contentDescription = stringResource(R.string.more),
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(23.dp),
                    )
                },
                entries = listOf(DropdownEntry(listOf(DropdownItem(text = stringResource(R.string.update_preferences))))),
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth().horizontalCutoutPadding().navigationBarsPadding()
                    .padding(horizontal = margin + UiSpacing.cardContent)
                    .padding(bottom = UiSpacing.updateActionBottom)
                    .height(UiSpacing.updateActionHeight)
                    .updateGlass(backdrop, StatusColors.updateActionFill(dark), if (dark) 0.55f else 0.65f)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        disabled()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.check_for_updates),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = StatusColors.updateActionText(dark),
                    maxLines = 1,
                )
            }
        },
    ) {
        item { Spacer(Modifier.height(topGap - TopAppBarDefaults.LargeTitleBottomPadding)) }
        item(key = "version") {
            Box(Modifier.fillMaxWidth().padding(horizontal = margin), contentAlignment = Alignment.TopCenter) {
                UpdateVersionCard(
                    dark, onChangelog,
                    Modifier.widthIn(max = UiSpacing.updateCardMaxWidth).fillMaxWidth().then(cardModifier),
                )
            }
        }
        if (release != null && changes != null) currentReleaseNotes(release, changes, margin)
        if (showStore) {
            item(key = "store") {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = margin)
                        .padding(top = if (release == null) UiSpacing.cardGap else 0.dp),
                    insideMargin = PaddingValues(),
                    cornerRadius = UiSpacing.updateCardCorner,
                ) {
                    ArrowPreference(title = stringResource(R.string.update_store), onClick = null)
                }
            }
        }
        item { Spacer(Modifier.height(UiSpacing.updateActionClearance - UiSpacing.section)) }
    }
}

@Composable
internal fun Modifier.updateGlass(backdrop: Backdrop?, fill: Color, mix: Float): Modifier {
    val radius = UiSpacing.updateActionHeight / 2
    if (backdrop == null) return squircleBackground(fill, radius)
    // 参考材质按物理像素定义折射边缘，Miuix 会按设备密度再次缩放。
    val pixelScale = GlassDefaults.SourceDensity / LocalDensity.current.density
    val style = remember(fill, mix, pixelScale) {
        val base = GlassStyles.CommonSmallNormal
        base.copy(
            blend = base.blend.copy(amount = 0.12f, brightness = 0.05f, darker = 0.08f),
            inner = base.inner.copy(bottom = 0.05f, tint = fill, tintStrength = 0.1f),
            edge = base.edge.copy(
                width = 60f * pixelScale, pow = 4f,
                thickness = 96f * pixelScale, reflectOffset = 600f * pixelScale,
            ),
            reflect = base.reflect.copy(lighten = 1f, strength = 0.8f),
            light = base.light.copy(
                directionX = -0.42f, directionY = 0.74f, directionZ = -1.15f,
                intensity = 1.6f, oppositeIntensity = 0.8f, angleRange = 1f,
            ),
            background = base.background.copy(unShade = mix),
            blur = base.blur.copy(small = 6f * GlassDefaults.SourceDensity),
        )
    }
    return glass(backdrop, GlassShape(radius), style = style)
}
