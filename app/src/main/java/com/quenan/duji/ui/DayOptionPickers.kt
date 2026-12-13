package com.quenan.duji.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import top.yukonga.miuix.kmp.basic.ColorPicker
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close2
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val EmojiCategories = listOf(
    R.string.emoji_celebrations to listOf("🎂", "🎉", "🎊", "🎁", "🎈", "🎓", "🎄", "🏆", "💍", "🧧"),
    R.string.emoji_people to listOf("👶", "🧒", "👩", "👨", "👵", "👴", "🧑‍🎓", "🧑‍💻", "👪", "🤝"),
    R.string.emoji_emotions to listOf("❤️", "🧡", "💛", "💚", "💙", "💜", "🥰", "😊", "🌟", "💌"),
    R.string.emoji_work_study to listOf("📚", "✏️", "🎒", "🏫", "💼", "💻", "📅", "📝", "🎯", "💡"),
    R.string.emoji_life to listOf("🏠", "🐱", "🐶", "☕", "🍰", "🍜", "🏃", "🎵", "🎬", "🛍️"),
    R.string.emoji_travel_nature to listOf("✈️", "🚄", "🚗", "🏖️", "🏔️", "🏕️", "🌸", "🌻", "🌈", "🌙"),
)

@Composable
internal fun DayEmojiPicker(
    show: Boolean,
    backdrop: Backdrop,
    currentEmoji: String?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    val custom = rememberTextFieldState()
    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.select_event_icon),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        startAction = { DayCloseButton(onDismiss) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth()
                .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.75f).dp)
                .scrollEndHaptic().overScrollVertical(),
            contentPadding = padding,
        ) {
            item { Spacer(Modifier.height(12.dp)) }
            dayCardGroup("emoji_controls", listOf(
                DayCardItem("remove") {
                    DayValueRow(stringResource(R.string.remove_icon), "", onClick = { onSelect(null) })
                },
                DayCardItem("custom") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassTextField(
                            state = custom,
                            label = stringResource(R.string.custom_emoji),
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            colors = GlassTextFieldDefaults.textFieldColors(backgroundColor = Color.Transparent),
                            modifier = Modifier.weight(1f),
                        )
                        GlassIconButton(onClick = {
                            custom.text.toString().trim().takeIf { it.isNotEmpty() }?.let(onSelect)
                        }) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Ok.toImageVector(),
                                contentDescription = stringResource(R.string.apply),
                                tint = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                },
            ))
            EmojiCategories.forEach { (title, emojis) ->
                item(key = "emoji_title/$title") { SmallTitle(stringResource(title)) }
                itemsIndexed(emojis.chunked(5), key = { index, _ -> "emoji_row/$title/$index" }) { _, row ->
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        row.forEach { emoji ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                GlassIconButton(
                                    onClick = { onSelect(emoji) },
                                    backdrop = backdrop,
                                    size = 44.dp,
                                    fill = if (emoji == currentEmoji) {
                                        MiuixTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    } else {
                                        GlassCardDefaults.color()
                                    },
                                    modifier = Modifier.semantics {
                                        contentDescription = emoji
                                        selected = emoji == currentEmoji
                                    },
                                ) {
                                    Text(emoji, fontSize = 26.sp)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
        }
    }
}

@Composable
internal fun DayTimePicker(
    show: Boolean,
    backdrop: Backdrop,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var hour by rememberSaveable { mutableIntStateOf(initialMinutes / 60) }
    var minute by rememberSaveable { mutableIntStateOf(initialMinutes % 60) }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.reminder_time),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.65f).dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                NumberPicker(
                    value = hour,
                    onValueChange = { hour = it },
                    range = 0..23,
                    label = { it.toString().padStart(2, '0') },
                    modifier = Modifier.weight(1f),
                )
                Text(":", style = MiuixTheme.textStyles.title1)
                NumberPicker(
                    value = minute,
                    onValueChange = { minute = it },
                    range = 0..59,
                    label = { it.toString().padStart(2, '0') },
                    modifier = Modifier.weight(1f),
                )
            }
            DayDialogActions(onCancel = onDismiss, onConfirm = { onConfirm(hour * 60 + minute) })
        }
    }
}

@Composable
internal fun DayColorPicker(
    show: Boolean,
    backdrop: Backdrop,
    initialColor: Int?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (Int?) -> Unit,
) {
    var selectedColor by rememberSaveable { mutableStateOf(initialColor) }
    val primary = MiuixTheme.colorScheme.primary.toArgb()
    var customColor by rememberSaveable { mutableIntStateOf(initialColor ?: primary) }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.event_color),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.65f).dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                (listOf<Color?>(null) + StatusColors.eventPresets).forEachIndexed { index, color ->
                    val isSelected = selectedColor == color?.toArgb()
                    val description = if (color == null) {
                        stringResource(R.string.no_color)
                    } else {
                        stringResource(R.string.preset_color, index)
                    }
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        GlassIconButton(
                            onClick = {
                                selectedColor = color?.toArgb()
                                if (color != null) customColor = color.toArgb()
                            },
                            backdrop = backdrop,
                            fill = color ?: GlassCardDefaults.color(),
                            size = 40.dp,
                            modifier = Modifier.semantics {
                                contentDescription = description
                                selected = isSelected
                            },
                        ) {
                            if (color == null || isSelected) {
                                Icon(
                                    imageVector = if (color == null) {
                                        MiuixIcons.Symbol.Close2.toImageVector()
                                    } else {
                                        MiuixIcons.Symbol.Ok.toImageVector()
                                    },
                                    contentDescription = null,
                                    tint = if (color != null && color.luminance() < 0.45f) {
                                        MiuixTheme.colorScheme.surface
                                    } else {
                                        MiuixTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            }
            ColorPicker(
                color = Color(customColor),
                onColorChanged = {
                    customColor = it.toArgb()
                    selectedColor = customColor
                },
                modifier = Modifier.fillMaxWidth(),
            )
            DayDialogActions(onCancel = onDismiss, onConfirm = { onConfirm(selectedColor) })
        }
    }
}

@Composable
internal fun DayCloseButton(onClick: () -> Unit) {
    GlassIconButton(onClick = onClick) {
        Icon(
            imageVector = MiuixIcons.Symbol.Close2.toImageVector(),
            contentDescription = stringResource(R.string.close),
            tint = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.size(28.dp),
        )
    }
}
