package com.quenan.duji.ui

import android.text.format.DateFormat
import androidx.collection.LongSet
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
private fun monthIndex(month: YearMonth) = firstMonth.until(month, ChronoUnit.MONTHS).toInt()
private val monthCount = monthIndex(YearMonth.from(DayCalendar.maximum)) + 1

@Stable
internal class CheckInCalendarState(
    val pager: PagerState,
    picker: MutableState<YearMonth?>,
) {
    val month: YearMonth get() = firstMonth.plusMonths(pager.currentPage.toLong())
    var pickerMonth by picker
}

@Composable
internal fun rememberCheckInCalendar(today: LocalDate): CheckInCalendarState {
    val current = monthIndex(YearMonth.from(DayCalendar.clamp(today)))
    val pager = rememberPagerState(initialPage = current) { monthCount }
    var previous by rememberSaveable { mutableIntStateOf(current) }
    SideEffect(current) {
        if (current != previous && pager.currentPage == previous) pager.requestScrollToPage(current)
        previous = current
    }
    val picker = rememberSaveable { mutableStateOf<YearMonth?>(null) }
    return remember(pager, picker) { CheckInCalendarState(pager, picker) }
}

@Composable
internal fun CheckInMonthDialog(calendar: CheckInCalendarState, backdrop: Backdrop?) {
    val initialMonth = calendar.pickerMonth ?: return
    var month by rememberSaveable { mutableStateOf(initialMonth) }
    var show by remember { mutableStateOf(true) }
    val resources = LocalContext.current.resources
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.check_in_select_month),
        onDismissRequest = { show = false },
        onDismissFinished = { calendar.pickerMonth = null },
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.65f).dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(Modifier.fillMaxWidth()) {
                DayDateNumberPicker(
                    value = month.year,
                    onValueChange = { month = month.withYear(it) },
                    range = DayCalendar.minimum.year..DayCalendar.maximum.year,
                    label = { resources.getString(R.string.picker_year, it) },
                    modifier = Modifier.weight(1f),
                )
                DayDateNumberPicker(
                    value = month.monthValue,
                    onValueChange = { month = month.withMonth(it) },
                    range = 1..12,
                    label = { resources.getString(R.string.picker_month, it) },
                    modifier = Modifier.weight(1f),
                )
            }
            DayDialogActions(
                onCancel = { show = false },
                onConfirm = {
                    calendar.pager.requestScrollToPage(monthIndex(month))
                    show = false
                },
            )
        }
    }
}

internal fun LazyListScope.checkInCalendar(
    calendar: CheckInCalendarState,
    today: LocalDate,
    days: LongSet,
    reveal: DaySheetRevealState?,
) {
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
                    onClickLabel = stringResource(R.string.check_in_select_month),
                ) { calendar.pickerMonth = month }.padding(UiSpacing.cardContent),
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
                modifier = Modifier.fillMaxWidth().padding(bottom = UiSpacing.cardContent).dayRowReveal(reveal, index = 0),
                key = { it },
                overscrollEffect = null,
            ) { page ->
                CalendarMonth(
                    month = firstMonth.plusMonths(page.toLong()),
                    today = today,
                    days = days,
                )
            }
        },
    ))
}

@Composable
private fun CalendarMonth(month: YearMonth, today: LocalDate, days: LongSet) {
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
                            CalendarDay(date, today, checked = date.toEpochDay() in days)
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
private fun CalendarDay(date: LocalDate, today: LocalDate, checked: Boolean) {
    val isToday = date == today
    val colors = MiuixTheme.colorScheme
    val decoration = when {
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
                if (status != null) stateDescription = status
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MiuixTheme.textStyles.body1,
            fontWeight = if (checked || isToday) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                checked -> colors.onPrimary
                isToday -> colors.primary
                date > today -> colors.onSurfaceVariantSummary
                else -> colors.onSurfaceContainer
            },
        )
    }
}
