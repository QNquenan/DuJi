package com.quenan.duji.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.DialogLayout

@Stable
internal class SheetSceneBackdrop(
    val backdrop: LayerBackdrop,
    internal val visible: MutableState<Boolean>,
    internal val captureModifier: Modifier,
) {
    fun onDismissFinished() {
        visible.value = false
    }
}

@Composable
internal fun rememberSheetSceneBackdrop(page: Backdrop?, show: Boolean): SheetSceneBackdrop {
    val visible = remember { mutableStateOf(show) }
    SideEffect { if (show) visible.value = true }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val background = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop(onDrawUnderlay = {
        drawRect(background)
        val coords = coordinates?.takeIf { it.isAttached }
        if (coords != null && page != null) {
            with(page) { drawBackdrop(this@rememberLayerBackdrop, coords) }
        }
    })
    return remember(backdrop, visible) {
        SheetSceneBackdrop(
            backdrop,
            visible,
            Modifier.onGloballyPositioned { coordinates = it }.layerBackdrop(backdrop),
        )
    }
}

@Composable
internal fun SheetSceneHost(scene: SheetSceneBackdrop, content: @Composable () -> Unit) {
    DialogLayout(
        visible = scene.visible,
        enableWindowDim = false,
        enableAutoLargeScreen = false,
        enterTransition = EnterTransition.None,
        exitTransition = ExitTransition.None,
    ) {
        // 一级遮罩与面板一起记录；二级弹层仍由外层 Scaffold 展示，避免自身采样。
        Scaffold(
            modifier = Modifier.fillMaxSize().then(scene.captureModifier),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
        ) { content() }
    }
}
