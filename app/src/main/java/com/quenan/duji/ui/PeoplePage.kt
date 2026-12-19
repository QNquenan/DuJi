package com.quenan.duji.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Icon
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
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun PeoplePage(
    bottomBarPadding: PaddingValues,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
) {
    var ascending by rememberSaveable { mutableStateOf(true) }
    var sortExpanded by remember { mutableStateOf(false) }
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
                emptyState(
                    title = if (query.isBlank()) R.string.people_empty else R.string.people_search_empty,
                    description = if (query.isBlank()) R.string.people_empty_description else R.string.people_search_empty_description,
                    icon = MiuixIcons.Symbol.ContactsBook,
                )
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
        emptyState(R.string.people_empty, R.string.people_empty_description, MiuixIcons.Symbol.ContactsBook)
    }
}
