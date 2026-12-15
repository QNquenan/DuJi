package com.quenan.duji.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.quenan.duji.MainActivity

@Composable
internal fun AppBackNavigation(predictiveEnabled: Boolean, content: @Composable () -> Unit) {
    val parent = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val activity = LocalActivity.current
    if (parent == null || activity == null) {
        content()
        return
    }
    val dispatcher = remember(parent, activity) {
        NavigationEventDispatcher(onBackCompletedFallback = {
            if (activity is MainActivity && activity.isTaskRoot) activity.moveTaskToBack(false)
            else activity.finish()
        })
    }
    val owner = remember(dispatcher) {
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = dispatcher
        }
    }
    val bridge = remember(dispatcher) { AppBackBridge() }
    SideEffect { bridge.predictiveEnabled = predictiveEnabled }
    DisposableEffect(parent, dispatcher, bridge) {
        parent.addHandler(bridge)
        dispatcher.addInput(bridge.input)
        onDispose {
            bridge.remove()
            dispatcher.removeInput(bridge.input)
            dispatcher.dispose()
        }
    }
    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = content)
}

private class AppBackBridge : NavigationEventHandler<NavigationEventInfo>(NavigationEventInfo.None, false) {
    val input = AppBackInput { hasHandlers -> isBackEnabled = hasHandlers || !predictiveEnabled }
    var predictiveEnabled = true
        set(value) {
            field = value
            isBackEnabled = input.hasHandlers || !value
        }
    private var forwardingGesture = false

    override fun onBackStarted(event: NavigationEvent) {
        forwardingGesture = predictiveEnabled
        if (forwardingGesture) input.start(event)
    }

    override fun onBackProgressed(event: NavigationEvent) {
        if (forwardingGesture) input.progress(event)
    }

    override fun onBackCancelled() {
        if (forwardingGesture) input.cancel()
        forwardingGesture = false
    }

    override fun onBackCompleted() {
        input.complete()
        forwardingGesture = false
    }
}

// Miuix 的弹层与 NavDisplay 共用 NavigationEvent；关闭预测时只转发完成事件。
private class AppBackInput(private val onEnabledChange: (Boolean) -> Unit) : NavigationEventInput() {
    var hasHandlers = false
        private set

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        hasHandlers = hasEnabledHandlers
        onEnabledChange(hasEnabledHandlers)
    }

    fun start(event: NavigationEvent) = dispatchOnBackStarted(event)
    fun progress(event: NavigationEvent) = dispatchOnBackProgressed(event)
    fun cancel() = dispatchOnBackCancelled()
    fun complete() = dispatchOnBackCompleted()
}
