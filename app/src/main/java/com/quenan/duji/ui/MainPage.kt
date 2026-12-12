package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private enum class MainTab(val title: Int, val emptyMessage: Int, val icon: VariableSymbol) {
    ThoseDays(R.string.those_days, R.string.those_days_empty, MiuixIcons.Symbol.Years),
    People(R.string.people, R.string.people_empty, MiuixIcons.Symbol.ContactsBook),
    CheckIn(R.string.check_in, R.string.check_in_empty, MiuixIcons.Symbol.Ok),
    Pomodoro(R.string.pomodoro, R.string.pomodoro_empty, MiuixIcons.Symbol.Timer),
}

@Composable
internal fun MainPage() {
    val tabs = MainTab.entries
    val pagerState = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    val backdrop = rememberBlurBackdrop()
    val scrollBehaviors = tabs.map { MiuixScrollBehavior() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            val page = pagerState.currentPage
            BlurredBar(backdrop) {
                AdaptiveTopAppBar(
                    title = stringResource(tabs[page].title),
                    scrollBehavior = scrollBehaviors[page],
                    backdrop = backdrop,
                )
            }
        },
        bottomBar = {
            val items = tabs.map { tab ->
                GlassNavigationItem(icon = tab.icon.toImageVector(), label = stringResource(tab.title))
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlassNavigationBar(
                    items = items,
                    selectedIndex = pagerState.currentPage,
                    onSelect = { page -> scope.launch { pagerState.springAnimateToPage(page) } },
                    backdrop = backdrop,
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 24.dp),
                )
            }
        },
    ) { contentPadding ->
        HorizontalPager(
            state = pagerState,
            // Record both visible pages in the same layer during horizontal transitions.
            modifier = Modifier.fillMaxSize().then(
                if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier,
            ),
            key = { tabs[it].name },
        ) { page ->
            MainTabContent(tabs[page], contentPadding, scrollBehaviors[page])
        }
    }
}

@Composable
private fun MainTabContent(tab: MainTab, contentPadding: PaddingValues, scrollBehavior: ScrollBehavior) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .horizontalCutoutPadding()
            .consumeWindowInsets(contentPadding)
            .scrollEndHaptic()
            .overScrollVertical()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = contentPadding,
    ) {
        item { Spacer(Modifier.height(12.dp)) }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
                insideMargin = PaddingValues(16.dp),
            ) {
                Text(
                    text = stringResource(tab.emptyMessage),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
    }
}

@Composable
private fun rememberBlurBackdrop(): LayerBackdrop? =
    if (isRuntimeShaderSupported()) rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface) else null

@Composable
private fun BlurredBar(backdrop: LayerBackdrop?, content: @Composable () -> Unit) {
    val color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface
    Box(modifier = Modifier.background(color)) { content() }
}

@Composable
private fun AdaptiveTopAppBar(title: String, scrollBehavior: ScrollBehavior, backdrop: LayerBackdrop?) {
    val configuration = LocalConfiguration.current
    GlassTopAppBar(
        title = title,
        expandable = configuration.screenWidthDp < 600 && configuration.screenHeightDp >= 480,
        progressiveBlur = backdrop != null,
        backdrop = backdrop,
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun Modifier.horizontalCutoutPadding(): Modifier = windowInsetsPadding(
    WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Horizontal),
)
