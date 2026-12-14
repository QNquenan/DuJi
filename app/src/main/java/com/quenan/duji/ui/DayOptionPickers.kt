package com.quenan.duji.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import top.yukonga.miuix.kmp.basic.ColorPalette
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val EmojiCategories = listOf(
    R.string.emoji_celebrations to listOf("🎂", "🎉", "🎊", "🎁", "🎈", "🎓", "🎄", "🏆", "💍", "🧧"),
    R.string.emoji_people to listOf("👶", "🧒", "👩", "👨", "👵", "👴", "🧑‍🎓", "🧑‍💻", "👪", "🤝"),
    R.string.emoji_emotions to listOf("❤️", "🧡", "💛", "💚", "💙", "💜", "🥰", "😊", "🌟", "💌"),
    R.string.emoji_work_study to listOf("📚", "✏️", "🎒", "🏫", "💼", "💻", "📅", "📝", "🎯", "💡"),
    R.string.emoji_life to listOf("🏠", "🐱", "🐶", "☕", "🍰", "🍜", "🏃", "🎵", "🎬", "🛍️"),
    R.string.emoji_travel_nature to listOf("✈️", "🚄", "🚗", "🏖️", "🏔️", "🏕️", "🌸", "🌻", "🌈", "🌙"),
).map { (title, emojis) -> title to emojis.chunked(5) }

private val PresetEmojis = EmojiCategories.flatMap { (_, rows) -> rows.flatten() }.toSet()

@Composable
internal fun DayEmojiPicker(
    show: Boolean,
    backdrop: Backdrop,
    currentEmoji: String?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    val custom = rememberTextFieldState(initialText = currentEmoji?.takeUnless { it in PresetEmojis }.orEmpty())
    var selectionMode by rememberSaveable {
        mutableIntStateOf(if (currentEmoji == null) 0 else if (currentEmoji in PresetEmojis) 1 else 2)
    }
    var selectedPreset by rememberSaveable { mutableStateOf(currentEmoji?.takeIf { it in PresetEmojis }) }
    val listState = rememberLazyListState()
    val cacheWindow = remember { LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 0.5f) }
    val reveal = rememberDaySheetReveal(show)
    var wasOpened by remember { mutableStateOf(show) }
    SideEffect { if (show) wasOpened = true }
    LaunchedEffect(custom) {
        snapshotFlow { custom.text.toString().trim() }.collect { value ->
            if (value.isNotEmpty()) selectionMode = 2
            else if (selectionMode == 2) selectionMode = 0
        }
    }
    val body: @Composable (PaddingValues) -> Unit = { padding ->
        CompositionLocalProvider(LocalDaySheetReveal provides if (show || wasOpened) reveal else null) {
            LazyColumn(
                state = listState,
                cacheWindow = cacheWindow,
                modifier = Modifier.fillMaxWidth()
                    .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.75f).dp)
                    .scrollEndHaptic().overScrollVertical(),
                contentPadding = padding,
            ) {
                item { Spacer(Modifier.height(12.dp)) }
                dayCardGroup("emoji_controls", listOf(
                    DayCardItem("no_icon") {
                        SwitchPreference(
                            title = stringResource(R.string.no_event_icon),
                            checked = selectionMode == 0,
                            onCheckedChange = { checked ->
                                selectionMode = if (checked) 0 else if (custom.text.isNotBlank()) 2 else 1
                                if (!checked && selectedPreset == null) selectedPreset = EmojiCategories.first().second.first().first()
                            },
                        )
                    },
                    DayCardItem("custom") {
                        Box(Modifier.squircleBorder(
                            width = if (selectionMode == 2) 2.dp else 0.dp,
                            color = MiuixTheme.colorScheme.primary,
                            cornerRadius = 20.dp,
                        )) {
                            DayInputRow(
                                title = stringResource(R.string.custom_emoji),
                                state = custom,
                                label = stringResource(R.string.input_emoji),
                                titleFontWeight = FontWeight.Bold,
                            )
                        }
                    },
                ))
                EmojiCategories.forEachIndexed { categoryIndex, (title, rows) ->
                    item(key = "emoji_title/$title", contentType = "emoji_title") {
                        DayRowReveal(index = 2 + categoryIndex * 3) { SmallTitle(stringResource(title)) }
                    }
                    itemsIndexed(
                        items = rows,
                        key = { index, _ -> "emoji_row/$title/$index" },
                        contentType = { _, _ -> "emoji_row" },
                    ) { rowIndex, row ->
                        DayRowReveal(index = 3 + categoryIndex * 3 + rowIndex) {
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                row.forEach { emoji ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        IconButton(
                                            onClick = {
                                                selectedPreset = emoji
                                                selectionMode = 1
                                            },
                                            backgroundColor = Color.Transparent,
                                            cornerRadius = 12.dp,
                                            modifier = Modifier.size(48.dp).squircleBorder(
                                                width = if (selectionMode == 1 && emoji == selectedPreset) 2.dp else 0.dp,
                                                color = MiuixTheme.colorScheme.primary,
                                                cornerRadius = 12.dp,
                                            ).semantics {
                                                contentDescription = emoji
                                                selected = selectionMode == 1 && emoji == selectedPreset
                                            },
                                        ) {
                                            Text(emoji, fontSize = 28.sp)
                                        }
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
    val latestBody by rememberUpdatedState(body)
    val preparedContent = remember { movableContentOf<PaddingValues> { latestBody(it) } }
    if (!show && !wasOpened) {
        DaySheetPreparation { preparedContent(PaddingValues()) }
    }
    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.select_event_icon),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        progressiveBlur = true,
        scrollOffset = {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat()
            else Float.MAX_VALUE
        },
        startAction = { DayCloseButton(onDismiss) },
        endAction = {
            DaySheetActionButton(MiuixIcons.Symbol.Ok, stringResource(R.string.confirm)) {
                onSelect(when (selectionMode) {
                    1 -> selectedPreset
                    2 -> custom.text.toString().trim().takeIf { it.isNotEmpty() }
                    else -> null
                })
            }
        },
    ) { padding -> preparedContent(padding) }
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
                    wrapAround = true,
                    label = { it.toString().padStart(2, '0') },
                    modifier = Modifier.weight(1f),
                )
                Text(":", style = MiuixTheme.textStyles.title1)
                NumberPicker(
                    value = minute,
                    onValueChange = { minute = it },
                    range = 0..59,
                    wrapAround = true,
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
    var customColor by rememberSaveable {
        mutableIntStateOf(initialColor?.takeIf { Color(it).alpha > 0f } ?: primary)
    }
    val options = remember {
        listOf<Int?>(Color.Transparent.toArgb(), null) + StatusColors.eventPresets.map { it.toArgb() }
    }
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
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEachIndexed { index, option ->
                    if (index == 2) {
                        VerticalDivider(modifier = Modifier.height(32.dp).padding(end = 8.dp))
                    }
                    val color = StatusColors.eventColor(option)
                    val isSelected = selectedColor == option
                    val description = when {
                        option == null -> stringResource(R.string.theme_color)
                        color.alpha == 0f -> stringResource(R.string.no_color)
                        else -> stringResource(R.string.preset_color, index - 1)
                    }
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        GlassIconButton(
                            onClick = {
                                selectedColor = option
                                if (color.alpha > 0f) customColor = color.toArgb()
                            },
                            inheritTopBarMaterial = false,
                            fill = if (color.alpha > 0f) color else GlassCardDefaults.color(),
                            shadow = null,
                            stroke = null,
                            size = 40.dp,
                            modifier = Modifier.squircleBorder(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = MiuixTheme.colorScheme.primary,
                                cornerRadius = 24.dp,
                            ).padding(4.dp).semantics {
                                contentDescription = description
                                selected = isSelected
                            },
                        ) {
                            if (color.alpha == 0f) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Close1.toImageVector(),
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            }
            ColorPalette(
                color = Color(customColor),
                onColorChanged = {
                    customColor = it.toArgb()
                    selectedColor = customColor
                },
                modifier = Modifier.fillMaxWidth(),
                showPreview = false,
            )
            DayColorHexInput(Color(customColor)) {
                customColor = it.toArgb()
                selectedColor = customColor
            }
            DayDialogActions(onCancel = onDismiss, onConfirm = { onConfirm(selectedColor) })
        }
    }
}

@Composable
internal fun DayCloseButton(onClick: () -> Unit, enabled: Boolean = true) {
    DaySheetActionButton(MiuixIcons.Symbol.Close1, stringResource(R.string.close), enabled, onClick)
}

@Composable
internal fun DaySheetActionButton(
    symbol: VariableSymbol,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    GlassIconButton(
        onClick = { if (enabled) onClick() },
        size = GlassBottomSheetDefaults.ButtonSize,
        modifier = Modifier.semantics { if (!enabled) disabled() },
    ) {
        Icon(
            painter = rememberSymbolPainter(symbol),
            contentDescription = contentDescription,
            tint = MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun DayColorHexInput(color: Color, onColorChanged: (Color) -> Unit) {
    val expected = color.toArgb().toUInt().toString(16).uppercase().padStart(8, '0')
    val state = rememberTextFieldState(initialText = expected)
    val currentExpected by rememberUpdatedState(expected)
    val currentOnColorChanged by rememberUpdatedState(onColorChanged)
    LaunchedEffect(expected) {
        if (state.text.toString() != expected) state.setTextAndPlaceCursorAtEnd(expected)
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { hex ->
            if (hex.length == 8 && hex != currentExpected) {
                hex.toUIntOrNull(16)?.let { currentOnColorChanged(Color(it.toInt())) }
            }
        }
    }
    GlassTextField(
        state = state,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation = DayHexInputTransformation,
        leadingIcon = { Text("HEX: #", modifier = Modifier.padding(start = 16.dp)) },
    )
}

private val DayHexInputTransformation = InputTransformation {
    val filtered = asCharSequence().filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        .toString().uppercase()
    if (asCharSequence().toString() != filtered) replace(0, length, filtered)
}.maxLengthReject(8)
