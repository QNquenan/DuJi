package com.quenan.duji.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import androidx.compose.ui.layout.ContentScale
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun personMonogram(name: String): String {
    val value = name.trim()
    if (value.isEmpty()) return ""
    return value.take(value.offsetByCodePoints(0, 1))
}

@Composable
internal fun PersonAvatar(
    path: String?,
    avatarStore: PersonAvatarStore,
    monogram: String,
    modifier: Modifier,
    cornerRadius: Dp,
    background: Color,
    textColor: Color,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path, avatarStore) {
        value = path?.let { avatarStore.load(it) }
    }
    val image = remember(bitmap) { bitmap?.asImageBitmap() }
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.squircleClip(cornerRadius),
        )
    } else {
        Box(
            modifier = modifier.squircleBackground(background, cornerRadius),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = monogram,
                style = MiuixTheme.textStyles.title2,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun PersonCardContent(
    item: PersonListItem,
    avatarStore: PersonAvatarStore,
    titleColor: Color,
    endAction: (@Composable () -> Unit)?,
) {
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
            PersonAvatar(
                path = person.avatarPath,
                avatarStore = avatarStore,
                monogram = item.monogram,
                modifier = Modifier.padding(end = UiSpacing.compactGap).size(52.dp)
                    .clearAndSetSemantics {},
                cornerRadius = 18.dp,
                background = avatarBackground,
                textColor = ink,
            )
        },
        endActions = if (item.daysUntilBirthday != null || endAction != null) {
            {
                item.daysUntilBirthday?.let { PersonCardBirthday(it) }
                endAction?.invoke()
            }
        } else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = person.name,
                color = titleColor,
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
            painter = painterResource(R.drawable.kubai_solid_cake),
            contentDescription = stringResource(R.string.person_birthday),
            tint = tint,
            modifier = Modifier.size(UiSpacing.cardFeatureIcon),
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
