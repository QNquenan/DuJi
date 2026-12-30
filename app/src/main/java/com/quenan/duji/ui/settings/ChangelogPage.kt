package com.quenan.duji.ui

import androidx.annotation.ArrayRes
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.BuildConfig
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val versionDate = DateTimeFormatter.ofPattern("yyMMdd", Locale.ROOT)

internal class ChangelogEntry(
    val version: String,
    @ArrayRes val changes: Int,
    val date: String = LocalDate.parse(version.substringAfterLast('-'), versionDate).toString(),
)

internal val changelog = listOf(
    ChangelogEntry("v1.0.0", R.array.changelog_1_0_0, "2026-12-30"),
    ChangelogEntry("v0.1.0-261230", R.array.changelog_261230),
    ChangelogEntry("v0.1.0-261229", R.array.changelog_261229),
    ChangelogEntry("v0.1.0-261228", R.array.changelog_261228),
    ChangelogEntry("v0.1.0-261222", R.array.changelog_261222),
    ChangelogEntry("v0.1.0-261220", R.array.changelog_261220),
    ChangelogEntry("v0.1.0-261215", R.array.changelog_261215),
    ChangelogEntry("v0.1.0-261214", R.array.changelog_261214),
    ChangelogEntry("v0.1.0-261213", R.array.changelog_261213),
)

internal val currentRelease = changelog.firstOrNull { it.version == BuildConfig.VERSION_NAME }

internal fun LazyListScope.currentReleaseNotes(version: String, date: String, changes: List<String>, margin: Dp) {
    item { Spacer(Modifier.height(UiSpacing.cardGap)) }
    groupedCardItems(
        horizontalPadding = margin,
        cornerRadius = UiSpacing.updateCardCorner,
        rows = buildList {
            add(DayCardItem("release_header") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = UiSpacing.updateCardHorizontal)
                        .padding(top = UiSpacing.changelogInset, bottom = UiSpacing.updateNotesHeaderGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = version, modifier = Modifier.weight(1f),
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp,
                    )
                    Text(
                        text = date, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 12.sp, letterSpacing = 0.3.sp,
                    )
                }
            })
            changes.forEachIndexed { index, note ->
                add(DayCardItem("release_note_$index") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = UiSpacing.updateCardHorizontal)
                            .padding(bottom = if (index == changes.lastIndex) UiSpacing.changelogInset else UiSpacing.updateDetailGap),
                    ) {
                        Spacer(Modifier.padding(top = 7.dp).size(3.dp).squircleBackground(
                            MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f), 1.5.dp,
                        ))
                        Spacer(Modifier.width(UiSpacing.updateDetailGap))
                        Text(
                            text = note, fontSize = 13.5.sp, lineHeight = 19.sp,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        )
                    }
                })
            }
        },
    )
}

@Composable
internal fun ChangelogPage(onBack: () -> Unit) {
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val topGap = if (wide) UiSpacing.section else UiSpacing.cardGap
    UpdatePageTheme {
        PageScaffold(
            title = stringResource(R.string.update_changelog),
            topBarContentModifier = Modifier.padding(horizontal = UiSpacing.updateBarInset),
            navigationIcon = { UpdateBackButton(onBack) },
        ) {
            item { Spacer(Modifier.height(topGap - TopAppBarDefaults.LargeTitleBottomPadding)) }
            groupedCardItems(
                horizontalPadding = if (wide) UiSpacing.updateWideHorizontal else UiSpacing.updatePageHorizontal,
                cornerRadius = UiSpacing.updateCardCorner,
                rows = changelog.mapIndexed { index, entry ->
                    DayCardItem(entry.version) { ChangelogRow(entry, index) }
                },
            )
        }
    }
}

@Composable
private fun ChangelogRow(entry: ChangelogEntry, index: Int) {
    var expanded by rememberSaveable { mutableStateOf(index < 3) }
    val arrow = animateFloatAsState(if (expanded) 90f else -90f, tween(200), label = "changelogArrow")
    val color = MiuixTheme.colorScheme.onSurfaceVariantActions
    val last = index == changelog.lastIndex
    Column {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(if (expanded) R.string.changelog_collapse else R.string.changelog_expand),
                ) { expanded = !expanded }
                .padding(
                    start = UiSpacing.updateCardVertical,
                    end = UiSpacing.changelogInset,
                    top = if (index == 0) UiSpacing.updateCardVertical else UiSpacing.changelogHeaderVertical,
                    bottom = if (last) UiSpacing.updateCardVertical else UiSpacing.changelogHeaderVertical,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.version,
                modifier = Modifier.weight(1f),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(text = entry.date, color = color, fontSize = 14.sp)
            Icon(
                imageVector = remember { MiuixIcons.Symbol.ChevronForward.toImageVector() },
                contentDescription = null,
                tint = color,
                modifier = Modifier.padding(start = UiSpacing.inlineGap).size(UiSpacing.cardCompactIcon)
                    .graphicsLayer { rotationZ = arrow.value },
            )
        }
        CapturedAnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220), expandFrom = Alignment.Top) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(200), shrinkTowards = Alignment.Top) + fadeOut(tween(120)),
        ) {
            Column(Modifier.padding(horizontal = UiSpacing.changelogInset).padding(bottom = UiSpacing.changelogListBottom)) {
                for (change in stringArrayResource(entry.changes)) {
                    Row(Modifier.padding(bottom = UiSpacing.changelogLineGap)) {
                        Text(text = "• ", fontSize = 14.sp, lineHeight = 22.sp, color = color)
                        Text(text = change, fontSize = 14.sp, lineHeight = 22.sp, color = color)
                    }
                }
            }
        }
        if (!last) HorizontalDivider(Modifier.padding(horizontal = UiSpacing.changelogInset))
    }
}
