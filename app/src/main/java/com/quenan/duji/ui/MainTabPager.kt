package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride

@Composable
internal fun MainTabPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    userScrollEnabled: Boolean = true,
    content: @Composable (Int) -> Unit,
) {
    val direction = LocalLayoutDirection.current
    val flingBehavior = PagerDefaults.flingBehavior(
        state = state,
        snapAnimationSpec = PagerNavigationSpringSpec,
    )
    Box(
        modifier = modifier.clipToBounds().pagerGestureOverride(
            pagerState = state,
            flingBehavior = flingBehavior,
            enabled = userScrollEnabled,
        ),
    ) {
        // Pager 仅驱动 Miuix 手势与吸附；实际页面不参与逐帧滚动布局。
        HorizontalPager(
            state = state,
            modifier = Modifier.fillMaxSize().clearAndSetSemantics {},
            userScrollEnabled = false,
            pageNestedScrollConnection = PagerGestureNestedScrollConnection,
            flingBehavior = flingBehavior,
            beyondViewportPageCount = 0,
        ) {
            Box(Modifier.fillMaxSize())
        }
        Layout(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val position = state.currentPage + state.currentPageOffsetFraction
                translationX = position * size.width * if (direction == LayoutDirection.Rtl) 1f else -1f
            },
            content = {
                repeat(state.pageCount) { page ->
                    key(page) {
                        val hidden = remember(state, page) {
                            computedStateOf {
                                abs(page - state.currentPage - state.currentPageOffsetFraction) >= 1f
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .nestedScroll(PagerGestureNestedScrollConnection)
                                .drawWithContent { if (!hidden.value) drawContent() }
                                .semantics { if (hidden.value) hideFromAccessibility() },
                        ) {
                            content(page)
                        }
                    }
                }
            },
        ) { measurables, constraints ->
            val pageWidth = constraints.maxWidth
            val pageHeight = constraints.maxHeight
            val pageConstraints = Constraints.fixed(pageWidth, pageHeight)
            val pages = measurables.map { it.measure(pageConstraints) }
            layout(pageWidth, pageHeight) {
                pages.forEachIndexed { index, page -> page.placeRelative(index * pageWidth, 0) }
            }
        }
    }
}
