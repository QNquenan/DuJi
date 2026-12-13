package com.quenan.duji.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.NumberPicker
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
    birthday: Boolean,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (Long, Boolean, Boolean) -> Unit,
) {
    var epoch by rememberSaveable { mutableStateOf(initialDate ?: DayCalendar.clamp(LocalDate.now()).toEpochDay()) }
    var useLunar by rememberSaveable { mutableStateOf(initialLunar) }
    var hideYear by rememberSaveable { mutableStateOf(initialHideYear && birthday) }
    val date = remember(epoch) { LocalDate.ofEpochDay(epoch) }
    val lunar = remember(date) { DayCalendar.lunar(date) }
    val monthResult by produceState<Pair<Int, List<LunarMonth>>?>(null, lunar.year) {
        value = withContext(Dispatchers.Default) { lunar.year to DayCalendar.months(lunar.year) }
    }
    val months = monthResult?.takeIf { it.first == lunar.year }?.second
    val resources = LocalContext.current.resources
    val monthNames = stringArrayResource(R.array.lunar_month_names)
    val dayNames = stringArrayResource(R.array.lunar_day_names)
    val scope = rememberCoroutineScope()
    var yearChangeJob by remember { mutableStateOf<Job?>(null) }
    var changingYear by remember { mutableStateOf(false) }

    fun changeLunarYear(year: Int) {
        yearChangeJob?.cancel()
        changingYear = true
        yearChangeJob = scope.launch {
            val nextMonths = withContext(Dispatchers.Default) { DayCalendar.months(year) }
            val next = nextMonths.firstOrNull { it.month == lunar.month && it.leap == lunar.leap }
                ?: nextMonths.firstOrNull { it.month == lunar.month }
                ?: nextMonths.last()
            epoch = next.date(lunar.day).toEpochDay()
            changingYear = false
        }
    }

    GlassDialog(
        show = show,
        backdrop = backdrop,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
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
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            )
            GlassSegmentedTabRow(
                tabs = listOf(stringResource(R.string.solar_calendar), stringResource(R.string.lunar_calendar)),
                selectedIndex = if (useLunar) 1 else 0,
                onSelect = {
                    yearChangeJob?.cancel()
                    changingYear = false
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
                    Text(stringResource(R.string.loading_dates), modifier = Modifier.padding(24.dp))
                } else {
                    val monthIndex = currentMonths.indexOfFirst { it.month == lunar.month && it.leap == lunar.leap }
                        .coerceAtLeast(0)
                    val month = currentMonths[monthIndex]
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        if (!hideYear) {
                            NumberPicker(
                                value = lunar.year,
                                onValueChange = ::changeLunarYear,
                                range = 1900..2100,
                                label = { resources.getString(R.string.picker_year, it) },
                                enabled = !changingYear,
                                modifier = Modifier.weight(1f),
                                textStyle = MiuixTheme.textStyles.main,
                            )
                        }
                        NumberPicker(
                            value = monthIndex,
                            onValueChange = { epoch = currentMonths[it].date(lunar.day).toEpochDay() },
                            range = currentMonths.indices,
                            label = {
                                val value = currentMonths[it]
                                val name = monthNames[value.month - 1]
                                if (value.leap) resources.getString(R.string.leap_month, name) else name
                            },
                            enabled = !changingYear,
                            modifier = Modifier.weight(1f),
                            textStyle = MiuixTheme.textStyles.main,
                        )
                        NumberPicker(
                            value = lunar.day,
                            onValueChange = { epoch = month.date(it).toEpochDay() },
                            range = month.firstSelectableDay..month.lastSelectableDay,
                            label = { dayNames[it - 1] },
                            enabled = !changingYear,
                            modifier = Modifier.weight(1f),
                            textStyle = MiuixTheme.textStyles.main,
                        )
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    if (!hideYear) {
                        NumberPicker(
                            value = date.year,
                            onValueChange = { epoch = date.withYear(it).toEpochDay() },
                            range = 1901..2100,
                            label = { resources.getString(R.string.picker_year, it) },
                            modifier = Modifier.weight(1f),
                            textStyle = MiuixTheme.textStyles.main,
                        )
                    }
                    NumberPicker(
                        value = date.monthValue,
                        onValueChange = { epoch = date.withMonth(it).toEpochDay() },
                        range = 1..12,
                        label = { resources.getString(R.string.picker_month, it) },
                        modifier = Modifier.weight(1f),
                        textStyle = MiuixTheme.textStyles.main,
                    )
                    NumberPicker(
                        value = date.dayOfMonth,
                        onValueChange = { epoch = date.withDayOfMonth(it).toEpochDay() },
                        range = 1..date.lengthOfMonth(),
                        label = { resources.getString(R.string.picker_day, it) },
                        modifier = Modifier.weight(1f),
                        textStyle = MiuixTheme.textStyles.main,
                    )
                }
            }
            DayDialogActions(
                onCancel = onDismiss,
                onConfirm = { onConfirm(epoch, useLunar, hideYear && birthday) },
                enabled = !changingYear && (!useLunar || months != null),
            )
        }
    }
}

@Composable
internal fun dayDateLabel(epoch: Long?, lunar: Boolean, hideYear: Boolean): String {
    if (epoch == null) return stringResource(R.string.please_select)
    val date = remember(epoch) { LocalDate.ofEpochDay(epoch) }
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
