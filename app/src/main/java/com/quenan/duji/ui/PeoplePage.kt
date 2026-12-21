package com.quenan.duji.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.people.Person
import com.quenan.duji.ui.theme.UiSpacing
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.Sort2
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun PeoplePage(
    bottomBarPadding: PaddingValues,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PeopleViewModel,
) {
    var ascending by rememberSaveable { mutableStateOf(true) }
    var sortExpanded by remember { mutableStateOf(false) }
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val sortAnchor = rememberGlassPopupAnchor()
    val sortLabel = stringResource(R.string.sort_people)
    PageScaffold(
        title = stringResource(R.string.people),
        bottomBarPadding = bottomBarPadding,
        searchLabel = stringResource(R.string.search_people),
        searchExpanded = searchExpanded,
        onSearchExpandedChange = {
            sortExpanded = false
            onSearchExpandedChange(it)
        },
        searchContent = { query, padding, listState, scrollBehavior ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().horizontalCutoutPadding()
                    .scrollEndHaptic().overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = padding,
            ) {
                peopleListItems(profiles, query, ascending)
                item { Spacer(Modifier.height(UiSpacing.section).navigationBarsPadding()) }
            }
        },
        navigationIcon = {
            TopBarIconButton(MiuixIcons.Symbol.Settings, stringResource(R.string.settings), onOpenSettings)
        },
        actions = {
            TopBarIconButton(
                icon = MiuixIcons.Symbol.Sort1,
                contentDescription = sortLabel,
                onClick = { sortExpanded = true },
                iconModifier = Modifier.glassPopupAnchorContent(sortAnchor),
                modifier = Modifier.glassPopupAnchor(
                    anchor = sortAnchor,
                    cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                    floating = true,
                ),
            )
        },
        topLayer = { backdrop ->
            DayDropdownMenu(
                show = sortExpanded,
                onDismissRequest = { sortExpanded = false },
                anchor = sortAnchor,
                backdrop = backdrop,
                anchorContent = {
                    Icon(
                        imageVector = remember { MiuixIcons.Symbol.Sort1.toImageVector() },
                        contentDescription = sortLabel,
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                },
                entries = listOf(DayMenuGroup(listOf(
                    DayMenuItem(
                        text = stringResource(R.string.sort_ascending),
                        icon = MiuixIcons.Symbol.Sort1,
                        summary = stringResource(R.string.people_sort_ascending_hint),
                        selected = ascending,
                        onClick = { ascending = true },
                    ),
                    DayMenuItem(
                        text = stringResource(R.string.sort_descending),
                        icon = MiuixIcons.Symbol.Sort2,
                        summary = stringResource(R.string.people_sort_descending_hint),
                        selected = !ascending,
                        onClick = { ascending = false },
                    ),
                ))),
            )
        },
    ) {
        peopleListItems(profiles, "", ascending)
    }
}

private fun LazyListScope.peopleListItems(profiles: List<Person>, query: String, ascending: Boolean) {
    val comparator = compareBy<Person, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
    val filtered = profiles.asSequence()
        .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        .sortedWith(if (ascending) comparator else comparator.reversed())
        .toList()
    if (filtered.isEmpty()) {
        emptyState(
            title = if (query.isBlank()) R.string.people_empty else R.string.people_search_empty,
            description = if (query.isBlank()) R.string.people_empty_description else R.string.people_search_empty_description,
            icon = MiuixIcons.Symbol.ContactsBook,
        )
        return
    }
    items(filtered, key = { it.id }, contentType = { "person_card" }) { person ->
        PersonCard(person)
    }
}

@Composable
private fun PersonCard(person: Person) {
    val initials = person.name.trim().take(2).ifEmpty { "?" }
    val gender = when (person.gender) {
        0 -> stringResource(R.string.person_gender_male)
        1 -> stringResource(R.string.person_gender_female)
        else -> stringResource(R.string.person_gender_unknown)
    }
    val metadata = listOf(person.relationship, gender, person.phone)
        .map(String::trim)
        .filter(String::isNotEmpty)
        .joinToString(" · ")
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
            .padding(bottom = UiSpacing.cardGap),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(UiSpacing.cardContent),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(
                text = initials,
                modifier = Modifier.size(52.dp)
                    .squircleBackground(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f), 18.dp)
                    .wrapContentSize(androidx.compose.ui.Alignment.Center),
                color = MiuixTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                style = MiuixTheme.textStyles.title4,
            )
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.weight(1f).padding(start = UiSpacing.itemGap),
            ) {
                Text(
                    text = person.name,
                    style = MiuixTheme.textStyles.main,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metadata.isNotEmpty()) {
                    Text(
                        text = metadata,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = UiSpacing.compactGap),
                    )
                }
            }
        }
    }
}
