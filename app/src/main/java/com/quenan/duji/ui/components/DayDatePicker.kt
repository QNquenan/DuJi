package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.calendar.DayCalendar
import com.quenan.duji.calendar.LunarDay
import com.quenan.duji.calendar.LunarMonth
import com.quenan.duji.data.day.DayRepeat
import com.quenan.duji.ui.theme.UiSpacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.NumberPickerDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialogDefaults
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.glassDialogSurface
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.layout.DialogMotion
import top.yukonga.miuix.kmp.layout.DialogSurfaceScope
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.springAnimateToPage

@Composable
internal fun DayDatePicker(
    show: Boolean,
    backdrop: Backdrop,
    initialDate: Long?,
    initialLunar: Boolean,
    initialHideYear: Boolean,
    repeatRule: DayRepeat,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (Long, Boolean, Boolean) -> Unit,
) {
    val birthday = repeatRule == DayRepeat.BIRTHDAY
    val weekly = repeatRule == DayRepeat.WEEKLY
    val monthly = repeatRule == DayRepeat.MONTHLY
    val initialEpoch = rememberSaveable { initialDate ?: DayCalendar.clamp(LocalDate.now()).toEpochDay() }
    var solarEpoch by rememberSaveable { mutableStateOf(initialEpoch) }
    var lunarEpoch by rememberSaveable { mutableStateOf(initialEpoch) }
    var lunarReady by remember { mutableStateOf(false) }
    var useLunar by rememberSaveable { mutableStateOf(initialLunar) }
    var hideYear by rememberSaveable { mutableStateOf(initialHideYear && birthday) }
    val date = remember(initialEpoch) { LocalDate.ofEpochDay(initialEpoch) }
    var weekday by rememberSaveable { mutableIntStateOf(date.dayOfWeek.value) }
    var monthDay by rememberSaveable { mutableIntStateOf(date.dayOfMonth) }
    val weekdayNames = stringArrayResource(R.array.weekday_names)
    val resources = LocalContext.current.resources
    val pagerState = rememberPagerState(initialPage = if (initialLunar) 1 else 0) { 2 }
    var confirmedSelection by remember { mutableStateOf<Triple<Long, Boolean, Boolean>?>(null) }

    DatePickerDialog(
        show = show,
        backdrop = backdrop,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            confirmedSelection?.let { (date, lunar, hidden) -> onConfirm(date, lunar, hidden) }
            onDismissFinished()
        },
    ) { dialogBackdrop ->
        Column(
            modifier = Modifier.fillMaxWidth()
                .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.65f).dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.target_date),
                style = MiuixTheme.textStyles.title4,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = UiSpacing.cardContent),
            )
            if (weekly) {
                DayDateNumberPicker(
                    value = weekday,
                    onValueChange = { weekday = it },
                    range = 1..7,
                    label = { weekdayNames[it - 1] },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (monthly) {
                DayDateNumberPicker(
                    value = monthDay,
                    onValueChange = { monthDay = it },
                    range = 1..31,
                    label = { resources.getString(R.string.picker_day, it) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.monthly_short_month_hint),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = UiSpacing.inlineGap),
                )
            } else {
                val calendarPage = if (useLunar) 1 else 0
                LaunchedEffect(calendarPage) {
                    pagerState.springAnimateToPage(calendarPage)
                }
                GlassSegmentedTabRow(
                    tabs = listOf(stringResource(R.string.solar_calendar), stringResource(R.string.lunar_calendar)),
                    selectedIndex = calendarPage,
                    onSelect = { useLunar = it == 1 },
                    backdrop = dialogBackdrop,
                    material = GlassDialogDefaults.material(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (birthday) {
                    SwitchPreference(
                        checked = hideYear,
                        onCheckedChange = { hideYear = it },
                        title = stringResource(R.string.hide_year),
                    )
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth().padding(top = UiSpacing.itemGap)
                        .height(NumberPickerDefaults.ItemHeight * 5),
                    userScrollEnabled = false,
                    beyondViewportPageCount = 1,
                    key = { it },
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    if (page == 0) {
                        SolarDayDatePicker(
                            epoch = solarEpoch,
                            hideYear = hideYear,
                            onSelect = { solarEpoch = it },
                        )
                    } else {
                        LunarDayDatePicker(
                            initialEpoch = lunarEpoch,
                            hideYear = hideYear,
                            onSelect = { lunarEpoch = it },
                            onReadyChange = { lunarReady = it },
                        )
                    }
                }
            }
            DayDialogActions(
                onCancel = onDismiss,
                onConfirm = {
                    val today = DayCalendar.clamp(LocalDate.now())
                    val selectedDate = when {
                        weekly -> today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(weekday))).toEpochDay()
                        monthly -> DayCalendar.monthlyAnchor(monthDay, today).toEpochDay()
                        useLunar -> lunarEpoch
                        else -> solarEpoch
                    }
                    confirmedSelection = Triple(selectedDate, useLunar && !weekly && !monthly, hideYear && birthday)
                    onDismiss()
                },
                enabled = weekly || monthly || (!pagerState.isScrollInProgress && (!useLunar || lunarReady)),
            )
        }
    }
}

@Composable
private fun DatePickerDialog(
    show: Boolean,
    backdrop: Backdrop,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    content: @Composable (Backdrop) -> Unit,
) {
    var surfaceScope by remember { mutableStateOf<DialogSurfaceScope?>(null) }
    val dialogBackdrop = rememberLayerBackdrop()
    val panelSurface = glassDialogSurface(backdrop)
    val insideMargin = DialogDefaults.insideMargin
    OverlayDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        insideMargin = DpSize.Zero,
        dimColor = GlassDialogDefaults.ScrimColor,
        motion = DialogMotion.Glass,
        surface = {
            surfaceScope = this
            Modifier.squircleClip(cornerRadius)
        },
    ) {
        surfaceScope?.let { scope ->
            Box {
                Box(Modifier.matchParentSize().pageBackdrop(dialogBackdrop).then(panelSurface(scope)))
                Box(Modifier.padding(horizontal = insideMargin.width, vertical = insideMargin.height)) {
                    content(dialogBackdrop)
                }
            }
        }
    }
}

@Composable
private fun SolarDayDatePicker(
    epoch: Long,
    hideYear: Boolean,
    onSelect: (Long) -> Unit,
) {
    val date = remember(epoch) { LocalDate.ofEpochDay(epoch) }
    val resources = LocalContext.current.resources
    Row(modifier = Modifier.fillMaxWidth()) {
        if (!hideYear) {
            DayDateNumberPicker(
                value = date.year,
                onValueChange = { onSelect(date.withYear(it).toEpochDay()) },
                range = 1901..2100,
                label = { resources.getString(R.string.picker_year, it) },
                modifier = Modifier.weight(1f),
            )
        }
        DayDateNumberPicker(
            value = date.monthValue,
            onValueChange = { onSelect(date.withMonth(it).toEpochDay()) },
            range = 1..12,
            label = { resources.getString(R.string.picker_month, it) },
            modifier = Modifier.weight(1f),
        )
        DayDateNumberPicker(
            value = date.dayOfMonth,
            onValueChange = { onSelect(date.withDayOfMonth(it).toEpochDay()) },
            range = 1..date.lengthOfMonth(),
            label = { resources.getString(R.string.picker_day, it) },
            modifier = Modifier.weight(1f),
        )
    }
}

private data class LunarPickerSelection(val lunar: LunarDay, val months: List<LunarMonth>)

@Composable
private fun LunarDayDatePicker(
    initialEpoch: Long,
    hideYear: Boolean,
    onSelect: (Long) -> Unit,
    onReadyChange: (Boolean) -> Unit,
) {
    var selection by remember { mutableStateOf<LunarPickerSelection?>(null) }
    var pendingYear by remember { mutableStateOf<Int?>(null) }
    var yearChangeJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val resources = LocalContext.current.resources
    val monthNames = stringArrayResource(R.array.lunar_month_names)
    val dayNames = stringArrayResource(R.array.lunar_day_names)
    LaunchedEffect(Unit) {
        selection = withContext(Dispatchers.Default) {
            val lunar = DayCalendar.lunar(LocalDate.ofEpochDay(initialEpoch))
            LunarPickerSelection(lunar, DayCalendar.months(lunar.year))
        }
        onReadyChange(true)
    }

    fun selectDate(current: LunarPickerSelection, month: LunarMonth, day: Int) {
        val next = month.date(day)
        val selectedDay = (next.toEpochDay() - month.start.toEpochDay() + 1).toInt()
        selection = current.copy(lunar = LunarDay(current.lunar.year, month.month, month.leap, selectedDay))
        onSelect(next.toEpochDay())
    }

    fun changeYear(year: Int) {
        val current = selection ?: return
        yearChangeJob?.cancel()
        pendingYear = year
        onReadyChange(false)
        yearChangeJob = scope.launch {
            val months = withContext(Dispatchers.Default) { DayCalendar.months(year) }
            val month = months.firstOrNull { it.month == current.lunar.month && it.leap == current.lunar.leap }
                ?: months.firstOrNull { it.month == current.lunar.month }
                ?: months.last()
            selectDate(LunarPickerSelection(current.lunar.copy(year = year), months), month, current.lunar.day)
            pendingYear = null
            onReadyChange(true)
        }
    }

    val current = selection
    if (current == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        val lunar = current.lunar
        val monthIndex = current.months.indexOfFirst { it.month == lunar.month && it.leap == lunar.leap }
            .coerceAtLeast(0)
        val month = current.months[monthIndex]
        val dateEnabled = pendingYear == null
        Row(modifier = Modifier.fillMaxWidth()) {
            if (!hideYear) {
                DayDateNumberPicker(
                    value = pendingYear ?: lunar.year,
                    onValueChange = ::changeYear,
                    range = 1900..2100,
                    label = { resources.getString(R.string.picker_year, it) },
                    modifier = Modifier.weight(1f),
                )
            }
            DayDateNumberPicker(
                value = monthIndex,
                onValueChange = { selectDate(current, current.months[it], lunar.day) },
                range = current.months.indices,
                label = {
                    val value = current.months[it]
                    val name = monthNames[value.month - 1]
                    if (value.leap) resources.getString(R.string.leap_month, name) else name
                },
                enabled = dateEnabled,
                modifier = Modifier.weight(1f),
            )
            DayDateNumberPicker(
                value = lunar.day,
                onValueChange = { selectDate(current, month, it) },
                range = month.firstSelectableDay..month.lastSelectableDay,
                label = { dayNames[it - 1] },
                enabled = dateEnabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun DayDateNumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    label: (Int) -> String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    key(range) {
        NumberPicker(
            value = value,
            onValueChange = onValueChange,
            range = range,
            label = label,
            enabled = enabled,
            modifier = modifier,
            textStyle = MiuixTheme.textStyles.main,
        )
    }
}

@Composable
internal fun dayDateLabel(
    epoch: Long?, lunar: Boolean, hideYear: Boolean,
    weekly: Boolean = false, monthly: Boolean = false,
): String {
    if (epoch == null) return stringResource(R.string.please_select)
    val date = remember(epoch) { LocalDate.ofEpochDay(epoch) }
    if (weekly) return stringArrayResource(R.array.weekday_names)[date.dayOfWeek.value - 1]
    if (monthly) return stringResource(R.string.monthly_day, date.dayOfMonth)
    if (!lunar) {
        return if (hideYear) {
            stringResource(R.string.solar_month_day, date.monthValue, date.dayOfMonth)
        } else {
            stringResource(R.string.solar_full_date, date.year, date.monthValue, date.dayOfMonth)
        }
    }
    val value = remember(date) { DayCalendar.lunar(date) }
    val monthName = stringArrayResource(R.array.lunar_month_names)[value.month - 1]
    val month = if (value.leap) stringResource(R.string.leap_month, monthName) else monthName
    val day = stringArrayResource(R.array.lunar_day_names)[value.day - 1]
    return if (hideYear) {
        stringResource(R.string.lunar_month_day, month, day)
    } else {
        stringResource(R.string.lunar_full_date, value.year, month, day)
    }
}
