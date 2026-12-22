package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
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
    val palette = StatusColors.eventPresets
    val accent = palette[Math.floorMod(person.id, palette.size.toLong()).toInt()]
    val ink = lerp(accent, colors.onSurface, 0.42f)
    val wash = remember(accent) {
        Brush.horizontalGradient(0f to accent.copy(alpha = 0.09f), 0.6f to accent.copy(alpha = 0f))
    }
    val configuration = LocalConfiguration.current
    val compact = configuration.screenWidthDp < 360 || configuration.fontScale > 1.2f
    val gender = when (person.gender) {
        0 -> stringResource(R.string.person_gender_male)
        1 -> stringResource(R.string.person_gender_female)
        else -> ""
    }
    val subtitle = listOf(
        if (compact) person.relationship else "",
        gender,
        person.phone.ifBlank { person.appellation },
    ).filter(String::isNotBlank).joinToString("  ·  ")
    BasicComponent(
        modifier = Modifier.background(wash),
        insideMargin = PaddingValues(UiSpacing.cardContent),
        startAction = {
            Text(
                text = item.monogram,
                modifier = Modifier.padding(end = UiSpacing.compactGap).size(52.dp)
                    .clearAndSetSemantics {}
                    .squircleBackground(accent.copy(alpha = 0.2f), 18.dp)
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
            if (!compact && person.relationship.isNotBlank()) {
                Text(
                    text = person.relationship,
                    modifier = Modifier.padding(start = UiSpacing.inlineGap).widthIn(max = 76.dp)
                        .squircleBackground(accent.copy(alpha = 0.13f), 12.dp)
                        .padding(horizontal = UiSpacing.inlineGap, vertical = 2.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
