package com.quenan.duji.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

@Stable
internal class MainPageWorkState(private val isMoving: () -> Boolean) {
    private var inputActive by mutableStateOf(false)
    private var releasePhase by mutableIntStateOf(0)
    var generation by mutableIntStateOf(0)
        private set

    val isBusy: Boolean get() = inputActive || isMoving()
    val presentationAllowed: Boolean get() = !isBusy && releasePhase >= 1
    val preparationAllowed: Boolean get() = !isBusy && releasePhase >= 2

    fun prioritizeTransition() {
        releasePhase = 0
        generation++
    }

    fun updateInputActive(active: Boolean) {
        inputActive = active
        if (active) prioritizeTransition()
    }

    fun pause() {
        releasePhase = 0
    }

    fun releasePresentation() {
        releasePhase = 1
    }

    fun releasePreparation() {
        releasePhase = 2
    }

    suspend fun awaitPresentation() {
        snapshotFlow { presentationAllowed }.first { it }
    }
}

@Composable
internal fun rememberMainPageWorkState(
    key: Any,
    isMoving: () -> Boolean,
): MainPageWorkState {
    val state = remember(key) { MainPageWorkState(isMoving) }
    LaunchedEffect(state) {
        snapshotFlow { state.isBusy to state.generation }.collectLatest { (busy, _) ->
            state.pause()
            if (!busy) {
                repeat(2) { withFrameNanos { } }
                state.releasePresentation()
                // 先让最新展示状态落帧，再恢复隐藏表单的逐行准备。
                repeat(2) { withFrameNanos { } }
                state.releasePreparation()
            }
        }
    }
    return state
}

internal fun Modifier.trackMainNavigationInput(state: MainPageWorkState): Modifier = pointerInput(state) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        state.updateInputActive(true)
        try {
            while (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) { }
        } finally {
            state.updateInputActive(false)
        }
    }
}

@Composable
internal fun <T> StateFlow<T>.collectAsStateWhenMainPageIdle(workState: MainPageWorkState): State<T> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val source = this
    return produceState(source.value, source, workState, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            source.collectLatest { latest ->
                workState.awaitPresentation()
                value = latest
            }
        }
    }
}
