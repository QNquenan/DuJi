package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun PageScaffold(
    title: String,
    bottomBarPadding: PaddingValues? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val backdrop = rememberBlurBackdrop()
    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = scrollBehavior.state
    val listState = rememberLazyListState()
    val isContentScrolled by remember(listState, scrollState) {
        computedStateOf { listState.canScrollBackward || scrollState.heightOffset < -1f }
    }
    val onOverscroll: (Float) -> Unit = remember(scrollState) {
        { scrollState.overscrollOffset = it }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BlurredBar(backdrop) {
                AdaptiveTopAppBar(
                    title = title,
                    isContentScrolled = isContentScrolled,
                    scrollBehavior = scrollBehavior,
                    backdrop = backdrop,
                    navigationIcon = navigationIcon,
                    actions = actions,
                )
            }
        },
    ) { topBarPadding ->
        val contentPadding = remember(topBarPadding, bottomBarPadding) {
            object : PaddingValues {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
                override fun calculateTopPadding() = topBarPadding.calculateTopPadding()
                override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
                override fun calculateBottomPadding() = bottomBarPadding?.calculateBottomPadding() ?: 0.dp
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .pageBackdrop(backdrop)
                .horizontalCutoutPadding()
                .consumeWindowInsets(contentPadding)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = onOverscroll)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = contentPadding,
        ) {
            content()
            item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
        }
    }
}

internal fun LazyListScope.emptyStateCard(message: Int) {
    item { Spacer(Modifier.height(12.dp)) }
    item {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
            insideMargin = PaddingValues(16.dp),
        ) {
            Text(
                text = stringResource(message),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
internal fun TopBarIconButton(
    icon: VariableSymbol,
    contentDescription: String,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
) {
    GlassIconButton(onClick = onClick) {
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
    val layoutDirection = LocalLayoutDirection.current
    TopBarIconButton(
        icon = MiuixIcons.Symbol.ChevronBackward,
        contentDescription = stringResource(R.string.back),
        onClick = onClick,
        iconModifier = Modifier.graphicsLayer {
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
    isContentScrolled: Boolean,
    scrollBehavior: ScrollBehavior,
    backdrop: LayerBackdrop?,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val configuration = LocalConfiguration.current
    GlassTopAppBar(
        title = title,
        isContentScrolled = isContentScrolled,
        expandable = configuration.screenWidthDp < 600 && configuration.screenHeightDp >= 480,
        progressiveBlur = backdrop != null,
        backdrop = backdrop,
        scrollBehavior = scrollBehavior,
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

@Composable
internal fun Modifier.horizontalCutoutPadding(): Modifier = windowInsetsPadding(
    WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Horizontal),
)
