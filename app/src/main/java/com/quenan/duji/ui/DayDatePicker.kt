package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.calendar.DayCalendar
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
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogDefaults
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
    var epoch by rememberSaveable { mutableStateOf(initialDate ?: DayCalendar.clamp(LocalDate.now()).toEpochDay()) }
    var useLunar by rememberSaveable { mutableStateOf(initialLunar) }
    var hideYear by rememberSaveable { mutableStateOf(initialHideYear && birthday) }
    val hidePickerYear = monthly || hideYear
    val date = remember(epoch) { LocalDate.ofEpochDay(epoch) }
    var weekday by rememberSaveable { mutableIntStateOf(date.dayOfWeek.value) }
    val weekdayNames = stringArrayResource(R.array.weekday_names)
    val lunar = remember(date) { DayCalendar.lunar(date) }
    var monthResult by remember { mutableStateOf<Pair<Int, List<LunarMonth>>?>(null) }
    LaunchedEffect(lunar.year, weekly) {
        if (!weekly && monthResult?.first != lunar.year) {
            monthResult = withContext(Dispatchers.Default) { lunar.year to DayCalendar.months(lunar.year) }
        }
    }
    val months = monthResult?.takeIf { it.first == lunar.year }?.second
    val resources = LocalContext.current.resources
    val monthNames = stringArrayResource(R.array.lunar_month_names)
    val dayNames = stringArrayResource(R.array.lunar_day_names)
    val scope = rememberCoroutineScope()
    var yearChangeJob by remember { mutableStateOf<Job?>(null) }
    var changingYear by remember { mutableStateOf(false) }
    var pendingYear by remember { mutableStateOf<Int?>(null) }
    var confirmedSelection by remember { mutableStateOf<Triple<Long, Boolean, Boolean>?>(null) }

    fun changeLunarYear(year: Int) {
        yearChangeJob?.cancel()
        changingYear = true
        pendingYear = year
        yearChangeJob = scope.launch {
            val nextMonths = withContext(Dispatchers.Default) { DayCalendar.months(year) }
            val next = nextMonths.firstOrNull { it.month == lunar.month && it.leap == lunar.leap }
                ?: nextMonths.firstOrNull { it.month == lunar.month }
                ?: nextMonths.last()
            monthResult = year to nextMonths
            epoch = next.date(lunar.day).toEpochDay()
            changingYear = false
            pendingYear = null
        }
    }

    fun selectDate(next: LocalDate) {
        yearChangeJob?.cancel()
        changingYear = false
        pendingYear = null
        epoch = next.toEpochDay()
    }

    GlassDialog(
        show = show,
        backdrop = backdrop,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            confirmedSelection?.let { (date, lunar, hidden) -> onConfirm(date, lunar, hidden) }
            onDismissFinished()
        },
    ) {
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
            } else {
                GlassSegmentedTabRow(
                    tabs = listOf(stringResource(R.string.solar_calendar), stringResource(R.string.lunar_calendar)),
                    selectedIndex = if (useLunar) 1 else 0,
                    onSelect = {
                        yearChangeJob?.cancel()
                        changingYear = false
                        pendingYear = null
                        useLunar = it == 1
                    },
                    backdrop = backdrop,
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
                if (useLunar) {
                    val currentMonths = months
                    if (currentMonths == null) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(top = UiSpacing.itemGap)
                                .height(NumberPickerDefaults.ItemHeight * 5),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val monthIndex = currentMonths.indexOfFirst { it.month == lunar.month && it.leap == lunar.leap }
                            .coerceAtLeast(0)
                        val month = currentMonths[monthIndex]
                        Row(modifier = Modifier.fillMaxWidth().padding(top = UiSpacing.itemGap)) {
                            if (!hidePickerYear) {
                                DayDateNumberPicker(
                                    value = pendingYear ?: lunar.year,
                                    onValueChange = ::changeLunarYear,
                                    range = 1900..2100,
                                    label = { resources.getString(R.string.picker_year, it) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            DayDateNumberPicker(
                                value = monthIndex,
                                onValueChange = { selectDate(currentMonths[it].date(lunar.day)) },
                                range = currentMonths.indices,
                                label = {
                                    val value = currentMonths[it]
                                    val name = monthNames[value.month - 1]
                                    if (value.leap) resources.getString(R.string.leap_month, name) else name
                                },
                                modifier = Modifier.weight(1f),
                            )
                            DayDateNumberPicker(
                                value = lunar.day,
                                onValueChange = { selectDate(month.date(it)) },
                                range = month.firstSelectableDay..month.lastSelectableDay,
                                label = { dayNames[it - 1] },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = UiSpacing.itemGap)) {
                        if (!hidePickerYear) {
                            DayDateNumberPicker(
                                value = date.year,
                                onValueChange = { selectDate(date.withYear(it)) },
                                range = 1901..2100,
                                label = { resources.getString(R.string.picker_year, it) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        DayDateNumberPicker(
                            value = date.monthValue,
                            onValueChange = { selectDate(date.withMonth(it)) },
                            range = 1..12,
                            label = { resources.getString(R.string.picker_month, it) },
                            modifier = Modifier.weight(1f),
                        )
                        DayDateNumberPicker(
                            value = date.dayOfMonth,
                            onValueChange = { selectDate(date.withDayOfMonth(it)) },
                            range = 1..date.lengthOfMonth(),
                            label = { resources.getString(R.string.picker_day, it) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            DayDialogActions(
                onCancel = onDismiss,
                onConfirm = {
                    val selectedDate = if (weekly) {
                        DayCalendar.clamp(LocalDate.now())
                            .with(TemporalAdjusters.nextOrSame(DayOfWeek.of(weekday))).toEpochDay()
                    } else epoch
                    confirmedSelection = Triple(selectedDate, useLunar && !weekly, hideYear && birthday)
                    onDismiss()
                },
                enabled = weekly || (!changingYear && (!useLunar || months != null)),
            )
        }
    }
}

@Composable
private fun DayDateNumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    label: (Int) -> String,
    modifier: Modifier = Modifier,
) {
    // Miuix 在回调后才清零滚动偏移，按已提交值重建滚轮，避免新值叠加旧偏移。
    key(value, range) {
        NumberPicker(
            value = value,
            onValueChange = onValueChange,
            range = range,
            label = label,
            modifier = modifier,
            textStyle = MiuixTheme.textStyles.main,
        )
    }
}

@Composable
internal fun dayDateLabel(epoch: Long?, lunar: Boolean, hideYear: Boolean, weekly: Boolean = false): String {
    if (epoch == null) return stringResource(R.string.please_select)
    val date = remember(epoch) { LocalDate.ofEpochDay(epoch) }
    if (weekly) return stringArrayResource(R.array.weekday_names)[date.dayOfWeek.value - 1]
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
