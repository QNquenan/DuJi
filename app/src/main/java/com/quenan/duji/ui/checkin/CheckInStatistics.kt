package com.quenan.duji.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.data.checkin.CheckInHistory
import com.quenan.duji.ui.theme.UiSpacing
import java.time.LocalDate
import java.time.YearMonth
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Activity
import top.yukonga.miuix.kmp.icon.symbol.Date
import top.yukonga.miuix.kmp.icon.symbol.DigitalStatistics
import top.yukonga.miuix.kmp.icon.symbol.Starred
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.checkInStatistics(
    calendar: CheckInCalendarState,
    today: LocalDate,
    history: CheckInHistory,
    transition: Modifier,
) {
    val row = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
        .padding(bottom = UiSpacing.cardGap)
    val currentMonth = YearMonth.from(today)
    item(key = "check_in_stats", contentType = "check_in_stats") {
        val month = calendar.month
        val label = if (month == currentMonth) R.string.check_in_this_month else R.string.check_in_selected_month
        Row(row) {
            CheckInMetric(MiuixIcons.Symbol.Date, label, history.countIn(month), transition)
            Spacer(Modifier.width(UiSpacing.cardGap))
            CheckInMetric(MiuixIcons.Symbol.DigitalStatistics, R.string.check_in_total, history.days.size, transition)
        }
    }
    item(key = "check_in_streaks", contentType = "check_in_stats") {
        Row(row) {
            CheckInMetric(MiuixIcons.Symbol.Activity, R.string.check_in_streak, history.currentStreak, transition)
            Spacer(Modifier.width(UiSpacing.cardGap))
            CheckInMetric(MiuixIcons.Symbol.Starred, R.string.check_in_longest_streak, history.longestStreak, transition)
        }
    }
}

@Composable
private fun RowScope.CheckInMetric(icon: VariableSymbol, @StringRes label: Int, days: Int, transition: Modifier) {
    val colors = MiuixTheme.colorScheme
    val styles = MiuixTheme.textStyles
    Card(
        modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {},
        insideMargin = PaddingValues(UiSpacing.cardContent),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = remember(icon) { icon.toImageVector() },
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(label),
                modifier = Modifier.padding(start = UiSpacing.inlineGap),
                color = colors.onSurfaceVariantSummary,
                style = styles.body2,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(11.sp, styles.body2.fontSize, 1.sp),
            )
        }
        val value = pluralStringResource(R.plurals.check_in_days, days, days)
        val unitStyle = SpanStyle(
            color = colors.onSurfaceVariantSummary,
            fontSize = styles.body2.fontSize,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = remember(value, unitStyle) {
                buildAnnotatedString {
                    append(value)
                    val unitStart = value.indexOfFirst { !it.isDigit() }
                    if (unitStart >= 0) addStyle(unitStyle, unitStart, value.length)
                }
            },
            modifier = Modifier.padding(top = UiSpacing.inlineGap).then(transition),
            style = styles.title1.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(styles.title4.fontSize, styles.title1.fontSize, 2.sp),
        )
    }
}
