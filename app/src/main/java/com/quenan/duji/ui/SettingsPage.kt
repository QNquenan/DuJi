package com.quenan.duji.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal enum class PersonalizationItem(val title: Int, val summary: Int) {
    THEME_MODE(R.string.appearance_mode, R.string.appearance_mode_summary),
    FOLLOW_SYSTEM(R.string.follow_system, R.string.follow_system_summary),
    MONET(R.string.monet_color, R.string.monet_color_summary),
    THEME_COLOR(R.string.change_theme_color, R.string.change_theme_color_summary),
    HOME_PAGE(R.string.default_home_page, R.string.default_home_page_summary),
    PREDICTIVE_BACK(R.string.predictive_back, R.string.predictive_back_summary),
}

@Composable
internal fun SettingsPage(onBack: () -> Unit, onPersonalization: (PersonalizationItem?) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    PageScaffold(
        title = stringResource(R.string.settings),
        navigationIcon = { BackNavigationIcon(onBack) },
        searchLabel = stringResource(R.string.search_settings),
        searchExpanded = expanded,
        onSearchExpandedChange = { expanded = it },
        searchContent = { query, padding, state, behavior ->
            SettingsSearchResults(query, padding, state, behavior) {
                expanded = false
                onPersonalization(it)
            }
        },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        settingsCard("personalization") {
            ArrowPreference(
                title = stringResource(R.string.personalization),
                onClick = { onPersonalization(null) },
            )
        }
    }
}

@Composable
private fun SettingsSearchResults(
    query: String,
    padding: PaddingValues,
    state: LazyListState,
    behavior: ScrollBehavior,
    onSelect: (PersonalizationItem?) -> Unit,
) {
    val entries = PersonalizationItem.entries.map {
        Triple(it, stringResource(it.title), stringResource(it.summary))
    }
    val personalization = stringResource(R.string.personalization)
    val matches = remember(query, entries) {
        val terms = query.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        entries.filter { (_, title, summary) -> terms.all { term ->
            "$personalization $title $summary".contains(term, ignoreCase = true)
        } }
    }
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize().horizontalCutoutPadding()
            .scrollEndHaptic().overScrollVertical().nestedScroll(behavior.nestedScrollConnection),
        contentPadding = padding,
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        if (query.isBlank()) {
            settingsCard("personalization") {
                ArrowPreference(title = personalization, onClick = { onSelect(null) })
            }
        }
        matches.forEach { (item, title, _) ->
            settingsCard(item.name) {
                ArrowPreference(title = title, summary = personalization, onClick = { onSelect(item) })
            }
        }
        if (matches.isEmpty()) {
            emptyState(R.string.settings_no_results, R.string.settings_no_results_summary, MiuixIcons.Symbol.Search)
        }
        item { Spacer(Modifier.height(UiSpacing.section).navigationBarsPadding()) }
    }
}

internal fun LazyListScope.settingsCard(key: String, content: @Composable () -> Unit) {
    item(key = key) {
        Card(
            modifier = Modifier.padding(horizontal = UiSpacing.pageHorizontal).padding(bottom = UiSpacing.cardGap),
            insideMargin = PaddingValues(),
        ) { content() }
    }
}

internal fun LazyListScope.settingsCardGroup(rows: List<DayCardItem>) {
    rows.forEachIndexed { index, row ->
        item(key = row.key) {
            val color = MiuixTheme.colorScheme.surfaceContainer
            val top = if (index == 0) CardDefaults.CornerRadius else 0.dp
            val bottom = if (index == rows.lastIndex) CardDefaults.CornerRadius else 0.dp
            Box(
                Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
                    .padding(bottom = if (index == rows.lastIndex) UiSpacing.cardGap else 0.dp)
                    .then(if (index != rows.lastIndex) Modifier.drawBehind {
                        drawRect(color, topLeft = Offset(0f, size.height), size = Size(size.width, 2f))
                    } else Modifier)
                    .then(if (top > 0.dp || bottom > 0.dp) {
                        Modifier.squircleSurface(color, top, top, bottom, bottom)
                    } else Modifier.background(color)),
            ) {
                row.content()
            }
        }
    }
}
