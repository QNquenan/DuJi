package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.data.people.Person
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Location
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.Phone
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PersonDetailPage(
    viewModel: PersonDetailViewModel,
    onBack: () -> Unit,
) {
    val detail = viewModel.state.collectAsStateWithLifecycle().value
    val person = detail?.person
    val listState = rememberLazyListState()
    val showName by remember(listState) {
        computedStateOf { listState.firstVisibleItemIndex > 0 }
    }
    PageScaffold(
        title = if (showName) person?.name.orEmpty() else "",
        compactTitle = true,
        listState = listState,
        navigationIcon = { BackNavigationIcon(onBack) },
        actions = {
            if (person != null) {
                TopBarIconButton(
                    icon = MiuixIcons.Symbol.Edit,
                    contentDescription = stringResource(R.string.edit_person),
                    onClick = { viewModel.openAction(PersonItemAction.EDIT, person) },
                )
            }
        },
        topLayer = { backdrop -> PersonActionOverlays(viewModel, backdrop) },
        backgroundContent = {
            val primary = MiuixTheme.colorScheme.primary
            Spacer(
                Modifier.fillMaxWidth().height(280.dp).background(
                    Brush.verticalGradient(listOf(primary.copy(alpha = 0.12f), primary.copy(alpha = 0f))),
                ),
            )
        },
    ) {
        if (detail == null) return@PageScaffold
        if (person == null) {
            item {
                Text(
                    text = stringResource(R.string.person_not_found),
                    modifier = Modifier.fillMaxWidth().padding(UiSpacing.pageHorizontal),
                    textAlign = TextAlign.Center,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        } else {
            personDetailContent(person, detail.daysUntilBirthday, viewModel.avatarStore)
        }
    }
}

private fun LazyListScope.personDetailContent(
    person: Person,
    daysUntilBirthday: Long?,
    avatarStore: PersonAvatarStore,
) {
    item(key = "identity") { PersonDetailHeader(person, avatarStore) }
    if (daysUntilBirthday != null) {
        item(key = "birthday") { PersonBirthdayCard(person, daysUntilBirthday) }
    }
    groupedCardItems(buildList {
        if (person.phone.isNotBlank()) add(DayCardItem("phone") {
            PersonDetailRow(MiuixIcons.Symbol.Phone, R.string.person_phone, person.phone)
        })
        if (person.address.isNotBlank()) add(DayCardItem("address") {
            PersonDetailRow(MiuixIcons.Symbol.Location, R.string.person_address, person.address)
        })
        if (person.website.isNotBlank()) add(DayCardItem("website") {
            PersonDetailRow(MiuixIcons.Symbol.Link, R.string.person_website, person.website)
        })
    })
    groupedCardItems(buildList {
        if (person.favoriteFoods.isNotBlank()) add(DayCardItem("foods") {
            PersonTags(R.string.person_favorite_foods, person.favoriteFoods)
        })
        if (person.dietaryRestrictions.isNotBlank()) add(DayCardItem("restrictions") {
            PersonTags(R.string.person_dietary_restrictions, person.dietaryRestrictions, StatusColors.danger())
        })
        if (person.hobbies.isNotBlank()) add(DayCardItem("hobbies") {
            PersonTags(R.string.person_hobbies, person.hobbies)
        })
    })
    if (person.notes.isNotBlank()) {
        groupedCardItems(listOf(DayCardItem("notes") {
            BasicComponent(
                title = stringResource(R.string.person_notes),
                startAction = { PersonDetailIcon(MiuixIcons.Symbol.Notes, MiuixTheme.colorScheme.onSurfaceVariantSummary) },
                bottomAction = { Text(text = person.notes, style = MiuixTheme.textStyles.body1) },
            )
        }))
    }
}

@Composable
private fun PersonDetailHeader(person: Person, avatarStore: PersonAvatarStore) {
    val colors = MiuixTheme.colorScheme
    val gender = when (person.gender) {
        0 -> stringResource(R.string.person_gender_male)
        1 -> stringResource(R.string.person_gender_female)
        else -> ""
    }
    val metadata = listOf(person.appellation, person.relationship, gender)
        .filter(String::isNotBlank).joinToString("  ·  ")
    val initials = remember(person.name) {
        val name = person.name.trim()
        name.take(name.offsetByCodePoints(0, minOf(2, name.codePointCount(0, name.length))))
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
            .padding(top = UiSpacing.cardGap, bottom = UiSpacing.section),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(96.dp).clearAndSetSemantics {}
                .squircleBackground(colors.surfaceContainer, 34.dp)
                .padding(UiSpacing.compactGap),
        ) {
            PersonAvatar(
                path = person.avatarPath,
                avatarStore = avatarStore,
                monogram = initials,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 30.dp,
                background = colors.primary.copy(alpha = 0.15f),
                textColor = colors.primary,
            )
        }
        Text(
            text = person.name,
            modifier = Modifier.padding(top = UiSpacing.itemGap).semantics { heading() },
            style = MiuixTheme.textStyles.title2,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        if (metadata.isNotEmpty()) {
            Text(
                text = metadata,
                modifier = Modifier.padding(top = UiSpacing.compactGap),
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PersonBirthdayCard(person: Person, days: Long) {
    val primary = MiuixTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
            .padding(bottom = UiSpacing.cardGap),
        insideMargin = PaddingValues(),
    ) {
        BasicComponent(
            modifier = Modifier.background(
                Brush.horizontalGradient(listOf(primary.copy(alpha = 0f), primary.copy(alpha = 0.10f))),
            ),
            startAction = { PersonDetailIcon(MiuixIcons.Symbol.Gift, primary) },
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(UiSpacing.inlineGap),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.padding(end = UiSpacing.inlineGap)) {
                    Text(
                        text = stringResource(R.string.person_birthday),
                        style = MiuixTheme.textStyles.main,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = dayDateLabel(person.birthdayEpochDay, person.birthdayLunar, person.birthdayHideYear),
                        modifier = Modifier.padding(top = UiSpacing.compactGap),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                BirthdayCountdown(days)
            }
        }
    }
}

@Composable
private fun BirthdayCountdown(days: Long) {
    val unit = stringResource(R.string.day_unit)
    val label = buildAnnotatedString {
        when (days) {
            0L -> append(stringResource(R.string.day_today))
            1L -> append(stringResource(R.string.person_birthday_tomorrow))
            else -> {
                append(days.toString())
                withStyle(SpanStyle(fontSize = 0.5.em, fontWeight = FontWeight.Medium)) {
                    append(" $unit")
                }
            }
        }
    }
    Text(
        text = label,
        style = if (days <= 1) MiuixTheme.textStyles.title4 else MiuixTheme.textStyles.title1,
        fontWeight = FontWeight.SemiBold,
        color = MiuixTheme.colorScheme.primary,
    )
}

@Composable
private fun PersonDetailIcon(symbol: VariableSymbol, tint: Color) {
    Icon(
        imageVector = remember(symbol) { symbol.toImageVector() },
        contentDescription = null,
        modifier = Modifier.padding(end = UiSpacing.compactGap).size(28.dp),
        tint = tint,
    )
}

@Composable
private fun PersonDetailRow(icon: VariableSymbol, title: Int, value: String) {
    val muted = MiuixTheme.colorScheme.onSurfaceVariantSummary
    BasicComponent(
        startAction = { PersonDetailIcon(icon, muted) },
        insideMargin = PaddingValues(horizontal = UiSpacing.cardContent, vertical = UiSpacing.itemGap),
    ) {
        Text(text = stringResource(title), style = MiuixTheme.textStyles.body2, color = muted)
        Text(text = value, modifier = Modifier.padding(top = UiSpacing.compactGap), style = MiuixTheme.textStyles.main)
    }
}

@Composable
private fun PersonTags(title: Int, values: String, tint: Color = MiuixTheme.colorScheme.primary) {
    val tags = remember(values) { values.lines().filter(String::isNotBlank) }
    BasicComponent(
        insideMargin = PaddingValues(horizontal = UiSpacing.cardContent, vertical = UiSpacing.itemGap),
    ) {
        Text(
            text = stringResource(title),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        FlowRow(
            modifier = Modifier.padding(top = UiSpacing.inlineGap),
            horizontalArrangement = Arrangement.spacedBy(UiSpacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(UiSpacing.inlineGap),
        ) {
            tags.forEach { tag ->
                Text(
                    text = tag,
                    modifier = Modifier.squircleBackground(tint.copy(alpha = 0.10f), 16.dp)
                        .padding(horizontal = UiSpacing.itemGap, vertical = UiSpacing.compactGap),
                    style = MiuixTheme.textStyles.body1,
                    color = lerp(tint, MiuixTheme.colorScheme.onSurface, 0.3f),
                )
            }
        }
    }
}
