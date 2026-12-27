package com.quenan.duji.ui

import androidx.collection.LongSet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.quenan.duji.R
import com.quenan.duji.data.checkin.CheckInHistory
import com.quenan.duji.data.checkin.checkInYearStart
import com.quenan.duji.ui.theme.UiSpacing
import java.time.LocalDate
import java.time.format.TextStyle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun LazyListScope.checkInHeatmap(today: LocalDate, history: CheckInHistory, reveal: DaySheetRevealState?) {
    val start = checkInYearStart(today)
    val inset = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.cardContent)
    groupedCardItems(listOf(
        DayCardItem("check_in_heatmap_header") {
            Row(
                modifier = inset.padding(top = UiSpacing.cardContent).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.check_in_past_year),
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = pluralStringResource(R.plurals.check_in_days, history.pastYearCount, history.pastYearCount),
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.dayRowReveal(reveal, index = 4),
                )
            }
        },
        DayCardItem("check_in_heatmap_grid") {
            CheckInHeatmapGrid(
                start, today, history.days,
                inset.padding(top = UiSpacing.itemGap).dayRowReveal(reveal, index = 4),
            )
        },
        DayCardItem("check_in_heatmap_months") {
            val locale = LocalConfiguration.current.locales[0]
            val months = remember(start, today, locale) {
                val span = today.toEpochDay() - start.toEpochDay()
                List(5) { start.plusDays(span * it / 4).month.getDisplayName(TextStyle.SHORT, locale) }
            }
            Row(
                modifier = inset.padding(top = UiSpacing.inlineGap, bottom = UiSpacing.cardContent)
                    .clearAndSetSemantics {},
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                months.forEach { month ->
                    Text(
                        text = month,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        },
    ))
}

@Composable
private fun CheckInHeatmapGrid(start: LocalDate, today: LocalDate, days: LongSet, modifier: Modifier) {
    val firstDay = start.toEpochDay()
    val dayCount = (today.toEpochDay() - firstDay).toInt() + 1
    val offset = start.dayOfWeek.value - 1
    val weeks = (offset + dayCount + 6) / 7
    val active = MiuixTheme.colorScheme.primary
    val inactive = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    Spacer(
        modifier.aspectRatio(weeks / 7f).drawWithCache {
            val columnWidth = size.width / weeks
            val rowHeight = size.height / 7
            val side = minOf(columnWidth, rowHeight) * 0.78f
            val cell = Path().apply { addSquircleRect(side, side, side * 0.26f) }
            val marked = Path()
            val unmarked = Path()
            for (index in 0 until dayCount) {
                val slot = offset + index
                val path = if (firstDay + index in days) marked else unmarked
                val x = slot / 7 * columnWidth + (columnWidth - side) / 2
                val y = slot % 7 * rowHeight + (rowHeight - side) / 2
                path.addPath(cell, Offset(x, y))
            }
            onDrawBehind {
                drawPath(unmarked, inactive)
                drawPath(marked, active)
            }
        },
    )
}
