package com.quenan.duji.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.checkInCalendar(today: LocalDate, days: Set<Long>) {
    val month = YearMonth.from(today)
    val first = month.atDay(1)
    val offset = first.dayOfWeek.value - 1
    val weeks = (offset + month.lengthOfMonth() + 6) / 7
    groupedCardItems(buildList {
        add(DayCardItem("month") {
            val locale = LocalConfiguration.current.locales[0]
            val title = remember(month, locale) {
                month.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale))
            }
            Text(
                title,
                modifier = Modifier.fillMaxWidth().padding(UiSpacing.cardContent),
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        })
        add(DayCardItem("weekdays") {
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
        })
        repeat(weeks) { week ->
            add(DayCardItem("week_$week") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = UiSpacing.inlineGap)
                        .padding(bottom = if (week == weeks - 1) UiSpacing.cardContent else UiSpacing.compactGap),
                ) {
                    repeat(7) { column ->
                        val day = week * 7 + column - offset + 1
                        if (day in 1..month.lengthOfMonth()) {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                CalendarDay(day, today.dayOfMonth, first.toEpochDay() + day - 1 in days)
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            })
        }
    })
}

@Composable
private fun CalendarDay(day: Int, today: Int, checked: Boolean) {
    val colors = MiuixTheme.colorScheme
    val decoration = when {
        checked -> Modifier.squircleBackground(colors.primary, UiSpacing.checkInDayCorner)
        day == today -> Modifier.squircleBorder(1.dp, colors.primary, UiSpacing.checkInDayCorner)
        else -> Modifier
    }
    val status = when {
        day == today && checked -> stringResource(R.string.check_in_done)
        checked -> stringResource(R.string.check_in_marked)
        day == today -> stringResource(R.string.day_today)
        else -> null
    }
    Box(
        modifier = Modifier.defaultMinSize(UiSpacing.checkInDaySize, UiSpacing.checkInDaySize)
            .then(decoration).semantics(mergeDescendants = true) { if (status != null) stateDescription = status },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.toString(),
            style = MiuixTheme.textStyles.body1,
            fontWeight = if (checked || day == today) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                checked -> colors.onPrimary
                day == today -> colors.primary
                day > today -> colors.onSurfaceVariantSummary
                else -> colors.onSurfaceContainer
            },
        )
    }
}
