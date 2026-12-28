package com.quenan.duji.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Unpin

internal class ItemPinAction(
    private val scope: CoroutineScope,
    private val update: suspend (Long, Boolean) -> Boolean,
) {
    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun setPinned(id: Long, pinned: Boolean) {
        scope.launch {
            val saved = try {
                update(id, pinned)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
            _messages.send(when {
                !saved -> R.string.pin_update_failed
                pinned -> R.string.item_pinned
                else -> R.string.item_unpinned
            })
        }
    }
}

@Composable
internal fun PinShortcutButton(pinned: Boolean, enabled: Boolean, onPinnedChange: (Boolean) -> Unit) {
    ItemShortcutButton(
        icon = if (pinned) MiuixIcons.Symbol.Unpin else MiuixIcons.Symbol.Pin,
        label = stringResource(if (pinned) R.string.unpin_item else R.string.pin_item),
        enabled = enabled,
    ) { onPinnedChange(!pinned) }
}

@Composable
internal fun PinnedDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = UiSpacing.section)
            .padding(top = UiSpacing.compactGap, bottom = UiSpacing.cardContent),
        thickness = 1.dp,
    )
}
