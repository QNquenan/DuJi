package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun PageScaffold(
    title: String,
    compactTitle: Boolean = false,
    titleAlpha: () -> Float = { 1f },
    topBarScrolled: Boolean? = null,
    topBarContentColor: Color? = null,
    topBarContentModifier: Modifier = Modifier,
    topBarBottomContent: @Composable () -> Unit = {},
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    bottomBarPadding: PaddingValues? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    searchLabel: String? = null,
    searchExpanded: Boolean = false,
    onSearchExpandedChange: (Boolean) -> Unit = {},
    searchContent: (@Composable (String, PaddingValues, LazyListState, ScrollBehavior) -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    pageLoad: PageLoadTransition? = null,
    backdrop: LayerBackdrop? = rememberBlurBackdrop(),
    topLayer: @Composable BoxScope.(LayerBackdrop?) -> Unit = {},
    backgroundContent: (@Composable (PaddingValues) -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = scrollBehavior.state
    val searchListState = rememberLazyListState()
    val barAlpha = rememberGlassSearchBarAlpha(searchExpanded)
    val isContentScrolled by remember(listState, scrollState) {
        computedStateOf { listState.canScrollBackward || scrollState.heightOffset < -1f }
    }
    val onOverscroll: (Float) -> Unit = remember(scrollState) {
        { scrollState.overscrollOffset = it }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = barAlpha.value }
                .then(if (searchExpanded) Modifier.clearAndSetSemantics {} else Modifier),
            contentWindowInsets = WindowInsets(0),
            bottomBar = { bottomBar?.invoke() },
            topBar = {
                BlurredBar(backdrop) {
                    val bar: @Composable () -> Unit = {
                        AdaptiveTopAppBar(
                            title = title,
                            compactTitle = compactTitle,
                            titleAlpha = titleAlpha,
                            isContentScrolled = topBarScrolled ?: isContentScrolled,
                            scrollBehavior = scrollBehavior,
                            backdrop = backdrop,
                            navigationIcon = navigationIcon,
                            actions = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(UiSpacing.inlineGap),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    actions()
                                }
                            },
                            contentModifier = topBarContentModifier.glassSearchBarTransition(searchExpanded, backdrop != null) { 1f },
                            bottomContent = {
                                topBarBottomContent()
                                if (searchLabel != null) {
                                    PageSearchHeader(searchLabel) { onSearchExpandedChange(true) }
                                }
                            },
                        )
                    }
                    if (topBarContentColor == null) bar() else MiuixTheme(
                        colors = MiuixTheme.colorScheme.copy(onSurface = topBarContentColor),
                    ) { bar() }
                }
            },
        ) { scaffoldPadding ->
            val contentPadding = remember(scaffoldPadding, bottomBarPadding) {
                object : PaddingValues {
                    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
                    override fun calculateTopPadding() = scaffoldPadding.calculateTopPadding()
                    override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
                    override fun calculateBottomPadding() = bottomBarPadding?.calculateBottomPadding() ?: 0.dp
                }
            }
            Box(Modifier.fillMaxSize().pageBackdrop(backdrop)) {
                backgroundContent?.invoke(contentPadding)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalCutoutPadding()
                        .then(pageLoad?.rowFade(listState) ?: Modifier)
                        .consumeWindowInsets(contentPadding)
                        .scrollEndHaptic()
                        .overScrollVertical(onOffsetChanged = onOverscroll)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = contentPadding,
                    verticalArrangement = verticalArrangement,
                ) {
                    content()
                    item {
                        val barHeight = if (bottomBar == null) 0.dp else scaffoldPadding.calculateBottomPadding()
                        Spacer(Modifier.height(UiSpacing.section + barHeight).navigationBarsPadding())
                    }
                }
            }
        }
        if (searchLabel != null && searchContent != null) {
            GlassSearchOverlay(
                expanded = searchExpanded,
                onDismissRequest = { onSearchExpandedChange(false) },
                horizontalInsetsModifier = Modifier.horizontalCutoutPadding(),
                label = searchLabel,
                scrollOffset = {
                    if (searchListState.firstVisibleItemIndex == 0) searchListState.firstVisibleItemScrollOffset.toFloat()
                    else Float.MAX_VALUE
                },
                blurEnabled = backdrop != null,
            ) { query ->
                LaunchedEffect(query) { searchListState.scrollToItem(0) }
                val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
                val searchPadding = remember(statusBarPadding) {
                    object : PaddingValues {
                        override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
                        override fun calculateTopPadding() = statusBarPadding.calculateTopPadding() +
                            GlassSearchOverlayDefaults.BarHeight + GlassSearchOverlayDefaults.VerticalPadding * 2
                        override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
                        override fun calculateBottomPadding() = 0.dp
                    }
                }
                searchContent(query, searchPadding, searchListState, scrollBehavior)
            }
        }
        topLayer(backdrop)
    }
}

@Composable
private fun PageSearchHeader(label: String, onClick: () -> Unit) {
    val height = GlassSearchOverlayDefaults.BarHeight
    val shape = remember(height) { GlassShape(height / 2) }
    Box(
        modifier = Modifier.fillMaxWidth().horizontalCutoutPadding()
            .padding(horizontal = UiSpacing.pageHorizontal, vertical = UiSpacing.inlineGap),
    ) {
        GlassIconButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
                .squircleBackground(MiuixTheme.colorScheme.surfaceContainerHigh, height / 2),
            size = height,
            shape = shape,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.cardContent),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = remember { MiuixIcons.Symbol.Search.toImageVector() },
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = UiSpacing.inlineGap),
                )
            }
        }
    }
}

@Composable
internal fun TopBarIconButton(
    icon: VariableSymbol,
    contentDescription: String,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    GlassIconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = remember(icon) { icon.toImageVector() },
            contentDescription = contentDescription,
            tint = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.size(28.dp).then(iconModifier),
        )
    }
}

@Composable
internal fun BackNavigationIcon(onClick: () -> Unit) {
    BackNavigationIcon(Modifier, Modifier, onClick)
}

@Composable
internal fun BackNavigationIcon(modifier: Modifier, iconModifier: Modifier, onClick: () -> Unit) {
    val layoutDirection = LocalLayoutDirection.current
    TopBarIconButton(
        icon = MiuixIcons.Symbol.ChevronBackward,
        contentDescription = stringResource(R.string.back),
        onClick = onClick,
        modifier = modifier,
        iconModifier = iconModifier.graphicsLayer {
            scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
        },
    )
}

@Composable
internal fun rememberBlurBackdrop(): LayerBackdrop? =
    if (isRuntimeShaderSupported()) rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface) else null

internal fun Modifier.pageBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop != null) layerBackdrop(backdrop) else this

@Composable
private fun BlurredBar(backdrop: LayerBackdrop?, content: @Composable () -> Unit) {
    val color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface
    Box(modifier = Modifier.background(color)) { content() }
}

@Composable
private fun AdaptiveTopAppBar(
    title: String,
    compactTitle: Boolean,
    titleAlpha: () -> Float,
    isContentScrolled: Boolean,
    scrollBehavior: ScrollBehavior,
    backdrop: LayerBackdrop?,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    contentModifier: Modifier = Modifier,
    bottomContent: @Composable () -> Unit = {},
) {
    val configuration = LocalConfiguration.current
    GlassTopAppBar(
        title = title,
        titleAlpha = titleAlpha,
        isContentScrolled = isContentScrolled,
        expandable = !compactTitle && configuration.screenWidthDp < 600 && configuration.screenHeightDp >= 480,
        progressiveBlur = backdrop != null,
        backdrop = backdrop,
        scrollBehavior = scrollBehavior,
        navigationIcon = navigationIcon,
        actions = actions,
        contentModifier = contentModifier,
        bottomContent = bottomContent,
    )
}

@Composable
internal fun Modifier.horizontalCutoutPadding(): Modifier = windowInsetsPadding(
    WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Horizontal),
)
