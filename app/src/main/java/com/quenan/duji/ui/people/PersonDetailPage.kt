package com.quenan.duji.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.people.Person
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalDate

@Composable
internal fun PersonDetailPage(
    viewModel: PersonDetailViewModel,
    onBack: () -> Unit,
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    PageScaffold(
        title = profile?.name ?: stringResource(R.string.people),
        compactTitle = true,
        navigationIcon = { BackNavigationIcon(onBack) },
    ) {
        if (profile == null) {
            item {
                Text(
                    text = stringResource(R.string.person_not_found),
                    modifier = Modifier.fillMaxWidth().padding(UiSpacing.pageHorizontal),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        } else {
            personDetailContent(profile!!)
        }
    }
}

private fun LazyListScope.personDetailContent(person: Person) {
    item {
        PersonDetailHeader(person)
    }
    val gender = when (person.gender) {
        0 -> "Male"
        1 -> "Female"
        else -> "Unknown"
    }
    val rows = buildList {
        add(R.string.person_gender to gender)
        addIfNotBlank(R.string.person_relationship, person.relationship)
        addIfNotBlank(R.string.person_appellation, person.appellation)
        addIfNotBlank(R.string.person_phone, person.phone)
        addIfNotBlank(R.string.person_address, person.address)
        addIfNotBlank(R.string.person_website, person.website)
        person.birthdayEpochDay?.let {
            add(R.string.person_birthday to LocalDate.ofEpochDay(it).toString())
        }
        addIfNotBlank(R.string.person_favorite_foods, person.favoriteFoods.lines().filter(String::isNotBlank).joinToString("、"))
        addIfNotBlank(R.string.person_dietary_restrictions, person.dietaryRestrictions.lines().filter(String::isNotBlank).joinToString("、"))
        addIfNotBlank(R.string.person_hobbies, person.hobbies.lines().filter(String::isNotBlank).joinToString("、"))
        addIfNotBlank(R.string.person_notes, person.notes)
    }
    dayCardGroup("person_detail", rows.mapIndexed { index, (title, value) ->
        DayCardItem("$title-$index") {
            PersonDetailRow(stringResource(title), value)
        }
    })
}

private fun MutableList<Pair<Int, String>>.addIfNotBlank(title: Int, value: String) {
    value.trim().takeIf(String::isNotEmpty)?.let { add(title to it) }
}

@Composable
private fun PersonDetailHeader(person: Person) {
    val initials = person.name.trim().take(2).ifEmpty { "?" }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
            .padding(bottom = UiSpacing.cardGap),
        insideMargin = PaddingValues(UiSpacing.cardContent),
    ) {
        Text(text = initials, style = MiuixTheme.textStyles.title2, color = MiuixTheme.colorScheme.primary)
        Text(
            text = person.name,
            modifier = Modifier.padding(top = UiSpacing.inlineGap),
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun PersonDetailRow(title: String, value: String) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.cardContent, vertical = UiSpacing.dayItemVertical),
    ) {
        Text(title, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        Text(value, modifier = Modifier.padding(top = UiSpacing.compactGap), style = MiuixTheme.textStyles.main)
    }
}
