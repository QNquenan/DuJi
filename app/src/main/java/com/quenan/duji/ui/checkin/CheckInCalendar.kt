package com.quenan.duji.ui

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.calendar.DayCalendar
import com.quenan.duji.ui.theme.UiSpacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val firstMonth = YearMonth.from(DayCalendar.minimum)
private fun monthIndex(date: LocalDate) = firstMonth.until(YearMonth.from(date), ChronoUnit.MONTHS).toInt()
private val monthCount = monthIndex(DayCalendar.maximum) + 1

@Stable
internal class CheckInCalendarState(
    val pager: PagerState,
    selection: MutableState<LocalDate?>,
    picker: MutableState<LocalDate?>,
) {
    val month: YearMonth get() = firstMonth.plusMonths(pager.currentPage.toLong())
    var selectedDate by selection
    var pickerDate by picker
}

@Composable
internal fun rememberCheckInCalendar(today: LocalDate): CheckInCalendarState {
    val current = monthIndex(DayCalendar.clamp(today))
    val pager = rememberPagerState(initialPage = current) { monthCount }
    var previous by rememberSaveable { mutableIntStateOf(current) }
    LaunchedEffect(current) {
        if (current != previous && pager.currentPage == previous) pager.requestScrollToPage(current)
        previous = current
    }
    val selection = rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val picker = rememberSaveable { mutableStateOf<LocalDate?>(null) }
    return remember(pager) { CheckInCalendarState(pager, selection, picker) }
}

@Composable
internal fun CheckInDateDialog(calendar: CheckInCalendarState, backdrop: Backdrop?) {
    val initialDate = calendar.pickerDate ?: return
    var date by rememberSaveable { mutableStateOf(initialDate.toEpochDay()) }
    var show by remember { mutableStateOf(true) }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.check_in_select_date),
        onDismissRequest = { show = false },
        onDismissFinished = { calendar.pickerDate = null },
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.65f).dp)
                .verticalScroll(rememberScrollState()),
        ) {
            SolarDayDatePicker(epoch = date, hideYear = false, onSelect = { date = it })
            DayDialogActions(
                onCancel = { show = false },
                onConfirm = {
                    val selected = LocalDate.ofEpochDay(date)
                    calendar.selectedDate = selected
                    calendar.pager.requestScrollToPage(monthIndex(selected))
                    show = false
                },
            )
        }
    }
}

internal fun LazyListScope.checkInCalendar(calendar: CheckInCalendarState, today: LocalDate, days: Set<Long>) {
    groupedCardItems(listOf(
        DayCardItem("check_in_month") {
            val month = calendar.month
            val locale = LocalConfiguration.current.locales[0]
            val formatter = remember(locale) {
                DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale)
            }
            Row(
                modifier = Modifier.fillMaxWidth().clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.check_in_select_date),
                ) {
                    calendar.pickerDate = calendar.selectedDate?.takeIf { YearMonth.from(it) == month }
                        ?: today.takeIf { YearMonth.from(it) == month } ?: month.atDay(1)
                }.padding(UiSpacing.cardContent),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = month.format(formatter),
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = remember { MiuixIcons.Symbol.ChevronForward.toImageVector() },
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = UiSpacing.compactGap).size(18.dp).rotate(90f),
                )
            }
        },
        DayCardItem("check_in_weekdays") {
            val locale = LocalConfiguration.current.locales[0]
            val labels = remember(locale) { DayOfWeek.entries.map { it.getDisplayName(TextStyle.SHORT, locale) } }
            Row(Modifier.fillMaxWidth().padding(horizontal = UiSpacing.inlineGap).padding(bottom = UiSpacing.inlineGap)) {
                labels.forEach { label ->
                    Text(
                        label, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                        style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        },
        DayCardItem("check_in_dates") {
            HorizontalPager(
                state = calendar.pager,
                modifier = Modifier.fillMaxWidth().padding(bottom = UiSpacing.cardContent),
                overscrollEffect = null,
            ) { page ->
                CalendarMonth(
                    month = firstMonth.plusMonths(page.toLong()),
                    today = today,
                    selectedDate = calendar.selectedDate,
                    days = days,
                )
            }
        },
    ))
}

@Composable
private fun CalendarMonth(month: YearMonth, today: LocalDate, selectedDate: LocalDate?, days: Set<Long>) {
    val offset = month.atDay(1).dayOfWeek.value - 1
    val length = month.lengthOfMonth()
    val weeks = (offset + length + 6) / 7
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.inlineGap)
            .heightIn(min = UiSpacing.checkInDaySize * 6 + UiSpacing.compactGap * 5),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        repeat(weeks) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { column ->
                    val day = week * 7 + column - offset + 1
                    if (day in 1..length) {
                        val date = month.atDay(day)
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CalendarDay(date, today, checked = date.toEpochDay() in days, isSelected = date == selectedDate)
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(date: LocalDate, today: LocalDate, checked: Boolean, isSelected: Boolean) {
    val isToday = date == today
    val colors = MiuixTheme.colorScheme
    val decoration = when {
        isSelected && checked -> Modifier.squircleBorder(1.dp, colors.primary, UiSpacing.checkInDayCorner)
            .padding(UiSpacing.compactGap).squircleBackground(colors.primary, UiSpacing.checkInDayCorner)
        isSelected -> Modifier.squircleBackground(colors.primary.copy(alpha = 0.12f), UiSpacing.checkInDayCorner)
            .squircleBorder(1.dp, colors.primary, UiSpacing.checkInDayCorner)
        checked -> Modifier.squircleBackground(colors.primary, UiSpacing.checkInDayCorner)
        isToday -> Modifier.squircleBorder(1.dp, colors.primary, UiSpacing.checkInDayCorner)
        else -> Modifier
    }
    val status = when {
        isToday && checked -> stringResource(R.string.check_in_done)
        checked -> stringResource(R.string.check_in_marked)
        isToday -> stringResource(R.string.day_today)
        else -> null
    }
    Box(
        modifier = Modifier.defaultMinSize(UiSpacing.checkInDaySize, UiSpacing.checkInDaySize)
            .then(decoration).semantics(mergeDescendants = true) {
                if (isSelected) selected = true
                if (status != null) stateDescription = status
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MiuixTheme.textStyles.body1,
            fontWeight = if (checked || isToday || isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                checked -> colors.onPrimary
                isToday || isSelected -> colors.primary
                date > today -> colors.onSurfaceVariantSummary
                else -> colors.onSurfaceContainer
            },
        )
    }
}
