package com.quenan.duji.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quenan.duji.R
import com.quenan.duji.data.settings.SettingsRepository
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private enum class SettingsRoute : NavKey { SETTINGS, PERSONALIZATION }

internal enum class PersonalizationItem(val title: Int, val summary: Int) {
    THEME_MODE(R.string.appearance_mode, R.string.appearance_mode_summary),
    FOLLOW_SYSTEM(R.string.follow_system, R.string.follow_system_summary),
    MONET(R.string.monet_color, R.string.monet_color_summary),
    THEME_COLOR(R.string.change_theme_color, R.string.change_theme_color_summary),
    HOME_PAGE(R.string.default_home_page, R.string.default_home_page_summary),
    PREDICTIVE_BACK(R.string.predictive_back, R.string.predictive_back_summary),
}

@Composable
internal fun SettingsPage(repository: SettingsRepository, onBack: () -> Unit) {
    val factory = remember(repository) { viewModelFactory { initializer { SettingsViewModel(repository) } } }
    val viewModel: SettingsViewModel = viewModel(factory = factory)
    val stack = rememberSaveable(saver = listSaver<NavBackStack, String>(
        save = { it.map { route -> (route as SettingsRoute).name } },
        restore = { it.map(SettingsRoute::valueOf).toMutableStateList<NavKey>() },
    )) { navBackStackOf(SettingsRoute.SETTINGS) }
    var target by rememberSaveable { mutableStateOf<PersonalizationItem?>(null) }
    NavDisplay(backStack = stack) {
        entry<SettingsRoute> { route ->
            when (route) {
                SettingsRoute.SETTINGS -> SettingsHomePage(onBack) { item ->
                    if (stack.lastOrNull() == SettingsRoute.SETTINGS) {
                        target = item
                        stack.add(SettingsRoute.PERSONALIZATION)
                    }
                }
                SettingsRoute.PERSONALIZATION -> PersonalizationPage(
                    viewModel = viewModel,
                    target = target,
                    onBack = { if (stack.size > 1) stack.removeLastOrNull() },
                )
            }
        }
    }
}

@Composable
private fun SettingsHomePage(onBack: () -> Unit, onPersonalization: (PersonalizationItem?) -> Unit) {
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
                summary = stringResource(R.string.personalization_summary),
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
        matches.forEach { (item, title, summary) ->
            settingsCard(item.name) {
                ArrowPreference(title = title, summary = "$personalization · $summary", onClick = { onSelect(item) })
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
