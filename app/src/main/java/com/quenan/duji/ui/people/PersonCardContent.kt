package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PersonCardContent(item: PersonListItem) {
    val person = item.person
    val colors = MiuixTheme.colorScheme
    val accent = StatusColors.eventColor(person.color)
    val ink = if (accent.alpha == 0f) colors.onSurface else lerp(accent, colors.onSurface, 0.42f)
    val wash = remember(accent) {
        Brush.horizontalGradient(0f to accent.copy(alpha = 0.09f), 0.6f to accent.copy(alpha = 0f))
    }
    val subtitle = listOf(
        person.relationship,
        person.appellation,
    ).filter(String::isNotBlank).joinToString("  ·  ")
    val avatarBackground = accent.copy(alpha = 0.22f).compositeOver(colors.surface)
    BasicComponent(
        modifier = Modifier.background(wash),
        insideMargin = PaddingValues(UiSpacing.cardContent),
        startAction = {
            Text(
                text = item.monogram,
                modifier = Modifier.padding(end = UiSpacing.compactGap).size(52.dp)
                    .clearAndSetSemantics {}
                    .squircleBackground(avatarBackground, 18.dp)
                    .wrapContentSize(),
                style = MiuixTheme.textStyles.title2,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                color = ink,
            )
        },
        endActions = item.daysUntilBirthday?.let { days ->
            { PersonCardBirthday(days) }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = person.name,
                modifier = Modifier.weight(1f, fill = false),
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                modifier = Modifier.padding(top = UiSpacing.compactGap),
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PersonCardBirthday(days: Long) {
    val colors = MiuixTheme.colorScheme
    val tint = if (days <= 1) colors.primary else colors.onSurfaceVariantSummary
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = remember { MiuixIcons.Symbol.Gift.toImageVector() },
            contentDescription = stringResource(R.string.person_birthday),
            tint = tint,
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = when (days) {
                0L -> stringResource(R.string.day_today)
                1L -> stringResource(R.string.person_birthday_tomorrow)
                else -> stringResource(R.string.day_count, days)
            },
            color = tint,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
        )
    }
}
