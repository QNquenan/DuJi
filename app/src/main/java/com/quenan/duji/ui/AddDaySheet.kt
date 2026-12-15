package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.calendar.DayCalendar
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayRepeat
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Alarm
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Cycle
import top.yukonga.miuix.kmp.icon.symbol.Date
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.icon.symbol.Months
import top.yukonga.miuix.kmp.icon.symbol.Weeks
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun AddDaySheet(
    show: Boolean,
    backdrop: Backdrop?,
    saveState: DaySaveState,
    preparationAllowed: () -> Boolean,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (DayDraft) -> Unit,
    initialDraft: DayDraft? = null,
) {
    val name = rememberTextFieldState(initialDraft?.name.orEmpty())
    val customCycle = rememberTextFieldState(initialDraft?.customCycleDays?.toString().orEmpty())
    var pinned by rememberSaveable { mutableStateOf(initialDraft?.pinned ?: false) }
    var repeat by rememberSaveable { mutableIntStateOf(initialDraft?.repeatRule?.ordinal ?: 0) }
    var targetDate by rememberSaveable { mutableStateOf(initialDraft?.targetEpochDay) }
    var lunar by rememberSaveable { mutableStateOf(initialDraft?.isLunar ?: false) }
    var hideYear by rememberSaveable { mutableStateOf(initialDraft?.hideYear ?: false) }
    var emoji by rememberSaveable { mutableStateOf(initialDraft?.emoji) }
    var includeStartDay by rememberSaveable { mutableStateOf(initialDraft?.includeStartDay ?: false) }
    var reminder by rememberSaveable {
        mutableIntStateOf(when (initialDraft?.reminderLeadDays) { 1 -> 1; 7 -> 2; else -> 0 })
    }
    var reminderMinutes by rememberSaveable { mutableIntStateOf(initialDraft?.reminderMinutes ?: (9 * 60)) }
    var preciseTime by rememberSaveable { mutableStateOf(initialDraft?.preciseTime ?: false) }
    var eventColor by rememberSaveable { mutableStateOf(initialDraft?.color) }
    var nameBackgroundColor by rememberSaveable { mutableStateOf(initialDraft?.nameBackgroundColor) }
    var overlay by rememberSaveable { mutableIntStateOf(0) }
    var overlayVisible by rememberSaveable { mutableStateOf(false) }
    var emojiPickerSession by rememberSaveable { mutableIntStateOf(0) }
    val sampleBackground = MiuixTheme.colorScheme.surface
    val themeColor = MiuixTheme.colorScheme.primary.toArgb()
    val formBackdrop = rememberLayerBackdrop(onDrawUnderlay = { drawRect(sampleBackground) })
    val reveal = rememberDaySheetReveal(show, cardMotion = true)
    val prepareEmojiPicker = show && !reveal.active
    var wasOpened by remember { mutableStateOf(show) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    SideEffect { if (show) wasOpened = true }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val scrollBehavior = rememberDaySheetScrollBehavior()
    val repeatOptions = stringArrayResource(R.array.repeat_options).toList()
    val reminderOptions = stringArrayResource(R.array.reminder_options).toList()
    val nameRequired = stringResource(R.string.event_name_required)
    val dateRequired = stringResource(R.string.target_date_required)
    val cycleRequired = stringResource(R.string.custom_cycle_required)
    val repeatRule = DayRepeat.entries[repeat]
    val birthday = repeatRule == DayRepeat.BIRTHDAY
    val monthly = repeatRule == DayRepeat.MONTHLY
    val weekly = repeatRule == DayRepeat.WEEKLY
    val custom = repeatRule == DayRepeat.CUSTOM
    val isSaving = saveState == DaySaveState.SAVING
    val saveFailed = stringResource(R.string.day_save_failed)
    LaunchedEffect(saveState, show) {
        if (show && saveState == DaySaveState.ERROR) {
            snackbar.newestSnackbarData()?.dismiss()
            snackbar.showSnackbar(saveFailed)
        }
    }

    fun openOverlay(value: Int) {
        if (isSaving) return
        overlay = value
        overlayVisible = true
    }

    val body: @Composable (PaddingValues) -> Unit = { padding ->
        CompositionLocalProvider(LocalDaySheetReveal provides if (show || wasOpened) reveal else null) {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.8f).dp),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth()
                        .then(if (overlay != 0 || dropdownExpanded || prepareEmojiPicker) Modifier.pageBackdrop(formBackdrop) else Modifier)
                        .horizontalCutoutPadding()
                        .scrollEndHaptic().overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = padding,
                ) {
                    item { Spacer(Modifier.height(12.dp)) }
                    dayCardGroup("name", listOf(
                        DayCardItem("input") {
                            DayInputRow(
                                title = stringResource(R.string.event_name),
                                state = name,
                                label = stringResource(R.string.required),
                                readOnly = isSaving,
                                textStyle = MiuixTheme.textStyles.main.copy(
                                    color = MiuixTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.End,
                                ),
                            )
                        },
                    ), revealIndex = 0)
                    dayCardGroup("repeat", buildList {
                        add(DayCardItem("pin") {
                            SwitchPreference(
                                checked = pinned,
                                onCheckedChange = { pinned = it },
                                title = stringResource(R.string.pin_event),
                                enabled = !isSaving,
                            )
                        })
                        add(DayCardItem("cycle") {
                            DayDropdownPreference(
                                items = repeatOptions,
                                icons = listOf(MiuixIcons.Symbol.Close1, MiuixIcons.Symbol.Weeks, MiuixIcons.Symbol.Months,
                                    MiuixIcons.Symbol.Years, MiuixIcons.Symbol.Gift, MiuixIcons.Symbol.Cycle),
                                selectedIndex = repeat,
                                onSelectedIndexChange = { repeat = it },
                                title = stringResource(R.string.repeat),
                                enabled = !isSaving,
                                backdrop = formBackdrop,
                                onExpandedChange = { dropdownExpanded = it },
                            )
                        })
                        if (custom) {
                            add(DayCardItem("custom") {
                                DayInputRow(
                                    title = stringResource(R.string.custom_cycle),
                                    state = customCycle,
                                    label = stringResource(R.string.custom_cycle_hint),
                                    readOnly = isSaving,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                            })
                        }
                    }, revealStartIndex = 1, revealIndex = 1)
                    if (!custom) {
                        dayCardGroup("date", listOf(
                            DayCardItem("target") {
                                DayValueRow(
                                    title = stringResource(R.string.target_date),
                                    enabled = !isSaving,
                                    value = dayDateLabel(targetDate, lunar, hideYear && birthday, weekly, monthly),
                                    onClick = { openOverlay(1) },
                                )
                            },
                        ), revealStartIndex = 4, revealIndex = 2)
                    }
                    dayCardGroup("icon", listOf(
                        DayCardItem("emoji") {
                            DayValueRow(
                                title = stringResource(R.string.event_icon),
                                enabled = !isSaving,
                                value = emoji ?: stringResource(R.string.not_set),
                                onClick = { openOverlay(2) },
                            )
                        },
                    ), revealStartIndex = 5, revealIndex = 3)
                    dayCardGroup("options", listOf(
                        DayCardItem("start_day") {
                            SwitchPreference(
                                checked = includeStartDay,
                                onCheckedChange = { includeStartDay = it },
                                title = stringResource(R.string.include_start_day),
                                enabled = !isSaving,
                            )
                        },
                        DayCardItem("reminder") {
                            DayDropdownPreference(
                                items = reminderOptions,
                                icons = listOf(MiuixIcons.Symbol.Alarm, MiuixIcons.Symbol.Date, MiuixIcons.Symbol.Weeks),
                                selectedIndex = reminder,
                                onSelectedIndexChange = { reminder = it },
                                title = stringResource(R.string.advance_reminder),
                                enabled = !isSaving,
                                backdrop = formBackdrop,
                                onExpandedChange = { dropdownExpanded = it },
                            )
                        },
                        DayCardItem("time") {
                            DayValueRow(
                                title = stringResource(R.string.reminder_time),
                                enabled = !isSaving,
                                value = "${(reminderMinutes / 60).toString().padStart(2, '0')}:${(reminderMinutes % 60).toString().padStart(2, '0')}",
                                onClick = { openOverlay(3) },
                            )
                        },
                        DayCardItem("precision") {
                            SwitchPreference(
                                checked = preciseTime,
                                onCheckedChange = { preciseTime = it },
                                title = stringResource(R.string.show_precise_time),
                                enabled = !isSaving,
                            )
                        },
                        DayCardItem("color") {
                            val previewColor = StatusColors.eventColor(eventColor)
                            DayValueRow(
                                title = stringResource(R.string.event_color),
                                enabled = !isSaving,
                                value = if (previewColor.alpha == 0f) stringResource(R.string.no_color) else null,
                                onClick = { openOverlay(4) },
                                preview = {
                                    if (previewColor.alpha > 0f) {
                                        Box(
                                            Modifier.padding(end = 8.dp).size(width = 36.dp, height = 22.dp)
                                                .squircleBackground(previewColor, 6.dp),
                                        )
                                    }
                                },
                            )
                        },
                        DayCardItem("name_background") {
                            val previewColor = StatusColors.eventColor(nameBackgroundColor)
                            DayValueRow(
                                title = stringResource(R.string.event_name_background),
                                enabled = !isSaving,
                                value = if (nameBackgroundColor == null || previewColor.alpha == 0f) stringResource(R.string.no_color) else null,
                                onClick = { openOverlay(5) },
                                preview = {
                                    if (nameBackgroundColor != null && previewColor.alpha > 0f) {
                                        Box(
                                            Modifier.padding(end = 8.dp).size(width = 36.dp, height = UiSpacing.dayNameBackgroundHeight)
                                                .squircleBackground(previewColor, UiSpacing.dayNameBackgroundCorner),
                                        )
                                    }
                                },
                            )
                        },
                    ), revealStartIndex = 6, revealIndex = 4)
                    item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
                }
                SnackbarHost(
                    state = snackbar,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).navigationBarsPadding(),
                )
            }
        }
    }
    val latestBody by rememberUpdatedState(body)
    val preparedContent = remember { movableContentOf<PaddingValues> { latestBody(it) } }
    if (!show && !wasOpened) {
        DaySheetPreparation(preparationAllowed) { preparedContent(PaddingValues()) }
    }

    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        title = stringResource(if (initialDraft == null) R.string.add_day else R.string.edit_day),
        allowDismiss = !isSaving,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        progressiveBlur = true,
        scrollOffset = {
            daySheetScrollOffset(listState, scrollBehavior)
        },
        startAction = { DayCloseButton(onDismiss, enabled = !isSaving) },
        endAction = {
            DaySheetActionButton(
                symbol = MiuixIcons.Symbol.Ok,
                contentDescription = stringResource(if (isSaving) R.string.saving_day else R.string.confirm),
                enabled = !isSaving && saveState != DaySaveState.SAVED,
                onClick = {
                    val interval = customCycle.text.toString().trim().toIntOrNull()
                    val message = when {
                        name.text.toString().trim().isEmpty() -> nameRequired
                        custom && (interval ?: 0) <= 0 -> cycleRequired
                        !custom && targetDate == null -> dateRequired
                        else -> null
                    }
                    if (message == null) {
                        val today = DayCalendar.clamp(LocalDate.now())
                        val preservedDate = initialDraft?.takeIf {
                            repeatRule == it.repeatRule && lunar == it.isLunar &&
                                (if (custom) interval == it.customCycleDays else targetDate == it.targetEpochDay)
                        }
                        val target = preservedDate?.let { LocalDate.ofEpochDay(it.targetEpochDay) } ?: when (repeatRule) {
                            DayRepeat.CUSTOM -> today.plusDays(requireNotNull(interval).toLong())
                            DayRepeat.WEEKLY -> today.with(TemporalAdjusters.nextOrSame(
                                LocalDate.ofEpochDay(requireNotNull(targetDate)).dayOfWeek,
                            ))
                            DayRepeat.MONTHLY -> DayCalendar.monthlyAnchor(
                                LocalDate.ofEpochDay(requireNotNull(targetDate)).dayOfMonth, today,
                            )
                            else -> LocalDate.ofEpochDay(requireNotNull(targetDate))
                        }
                        onConfirm(DayDraft(
                            name = name.text.toString().trim(),
                            targetEpochDay = target.toEpochDay(),
                            isLunar = preservedDate?.isLunar ?: (lunar && !weekly && !monthly && !custom),
                            repeatRule = repeatRule,
                            customCycleDays = interval.takeIf { custom },
                            pinned = pinned,
                            hideYear = monthly || (hideYear && birthday),
                            emoji = emoji,
                            includeStartDay = includeStartDay,
                            reminderLeadDays = when (reminder) { 1 -> 1; 2 -> 7; else -> 0 },
                            reminderMinutes = reminderMinutes,
                            preciseTime = preciseTime,
                            color = eventColor,
                            nameBackgroundColor = nameBackgroundColor,
                        ))
                    } else {
                        scope.launch {
                            snackbar.newestSnackbarData()?.dismiss()
                            snackbar.showSnackbar(message)
                        }
                    }
                },
            )
        },
    ) { padding -> preparedContent(padding) }

    val dismissOverlay = { overlayVisible = false }
    val finishOverlay = { overlay = 0 }
    if (overlay == 2 || (prepareEmojiPicker && overlay == 0 && !dropdownExpanded)) {
        key(emojiPickerSession) {
            DayEmojiPicker(
                show = show && overlay == 2 && overlayVisible,
                backdrop = formBackdrop,
                currentEmoji = emoji,
                onDismiss = dismissOverlay,
                onDismissFinished = {
                    finishOverlay()
                    emojiPickerSession++
                },
                onSelect = {
                    emoji = it
                    overlayVisible = false
                },
            )
        }
    }
    when (overlay) {
        1 -> DayDatePicker(
            show = show && overlayVisible,
            backdrop = formBackdrop,
            initialDate = targetDate,
            initialLunar = lunar,
            initialHideYear = hideYear,
            repeatRule = repeatRule,
            onDismiss = dismissOverlay,
            onDismissFinished = finishOverlay,
            onConfirm = { date, isLunar, hidden ->
                targetDate = date
                lunar = isLunar
                hideYear = hidden
                overlayVisible = false
            },
        )
        3 -> DayTimePicker(
            show = show && overlayVisible,
            backdrop = formBackdrop,
            initialMinutes = reminderMinutes,
            onDismiss = dismissOverlay,
            onDismissFinished = finishOverlay,
            onConfirm = {
                reminderMinutes = it
                overlayVisible = false
            },
        )
        4 -> DayColorPicker(
            show = show && overlayVisible,
            backdrop = formBackdrop,
            initialColor = eventColor,
            onDismiss = dismissOverlay,
            onDismissFinished = finishOverlay,
            onConfirm = {
                eventColor = it
                overlayVisible = false
            },
        )
        5 -> DayColorPicker(
            show = show && overlayVisible,
            backdrop = formBackdrop,
            initialColor = nameBackgroundColor ?: Color.Transparent.toArgb(),
            title = stringResource(R.string.event_name_background),
            onDismiss = dismissOverlay,
            onDismissFinished = finishOverlay,
            onConfirm = {
                nameBackgroundColor = it ?: themeColor
                overlayVisible = false
            },
        )
    }
}
