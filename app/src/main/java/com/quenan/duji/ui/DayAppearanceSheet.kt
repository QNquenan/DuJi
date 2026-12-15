package com.quenan.duji.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun DayAppearanceSheet(
    show: Boolean,
    effects: Boolean,
    draft: DayAppearanceDraft,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val scroll = rememberLazyListState()
    val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() * 0.52f }
    GlassBottomSheet(
        show = show, backdrop = backdrop, renderInRootScaffold = false,
        title = stringResource(if (effects) R.string.background_effects else R.string.event_color),
        onDismissRequest = onDismiss, onDismissFinished = onDismissFinished,
        progressiveBlur = true, startAction = { DayCloseButton(onDismiss) },
        scrollOffset = { if (scroll.firstVisibleItemIndex == 0) scroll.firstVisibleItemScrollOffset.toFloat() else Float.MAX_VALUE },
    ) { padding ->
        LazyColumn(Modifier.fillMaxWidth().height(height).scrollEndHaptic().overScrollVertical(),
            state = scroll, contentPadding = padding) {
            item { Spacer(Modifier.height(UiSpacing.itemGap)) }
            if (effects) {
                item {
                    GlassCard(Modifier.fillMaxWidth().padding(bottom = UiSpacing.cardGap)) {
                        Column(Modifier.padding(UiSpacing.cardContent)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(R.string.background_brightness))
                                Text(draft.brightness.roundToInt().let { if (it > 0) "+$it" else it.toString() })
                            }
                            Slider(value = draft.brightness, onValueChange = { draft.brightness = it.roundToInt().toFloat() },
                                enabled = draft.bitmap != null, valueRange = -50f..50f, keyPoints = listOf(0f))
                        }
                    }
                }
                item {
                    GlassCard(Modifier.fillMaxWidth().padding(bottom = UiSpacing.cardGap)) {
                        SwitchPreference(title = stringResource(R.string.background_blur), checked = draft.blur,
                            enabled = draft.bitmap != null, onCheckedChange = { draft.blur = it })
                    }
                }
            } else {
                item { Column { DayEventColorControls(draft.color, { draft.color = it }) } }
            }
            item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
        }
    }
}
