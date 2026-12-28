package com.quenan.duji.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal enum class PersonalizationItem(
    val title: Int,
    val summary: Int,
    @DrawableRes val icon: Int,
    val iconBackground: Color,
) {
    THEME_MODE(
        R.string.appearance_mode, R.string.appearance_mode_summary,
        R.drawable.kubai_mono_moon_star, StatusColors.settingsThemeMode,
    ),
    FOLLOW_SYSTEM(
        R.string.follow_system, R.string.follow_system_summary,
        R.drawable.kubai_mono_monitor, StatusColors.settingsFollowSystem,
    ),
    MONET(
        R.string.monet_color, R.string.monet_color_summary,
        R.drawable.kubai_mono_pipette, StatusColors.settingsMonet,
    ),
    THEME_COLOR(
        R.string.change_theme_color, R.string.change_theme_color_summary,
        R.drawable.kubai_mono_palette, StatusColors.settingsThemeColor,
    ),
    HOME_PAGE(
        R.string.default_home_page, R.string.default_home_page_summary,
        R.drawable.kubai_mono_home, StatusColors.settingsHomePage,
    ),
    PREDICTIVE_BACK(
        R.string.predictive_back, R.string.predictive_back_summary,
        R.drawable.kubai_mono_undo, StatusColors.settingsPredictiveBack,
    ),
}

@Composable
internal fun SettingsItemIcon(item: PersonalizationItem) = SettingsItemIcon(item.icon, item.iconBackground)

@Composable
private fun SettingsItemIcon(@DrawableRes icon: Int, background: Color) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = StatusColors.settingsIcon,
        modifier = Modifier.padding(end = UiSpacing.compactGap)
            .size(UiSpacing.settingsIconSize)
            .squircleBackground(background, UiSpacing.settingsIconCorner)
            .padding(UiSpacing.settingsIconInset),
    )
}

private fun LazyListScope.personalizationCard(onClick: () -> Unit) {
    settingsCard("personalization") {
        ArrowPreference(
            title = stringResource(R.string.personalization),
            startAction = { SettingsItemIcon(R.drawable.kubai_mono_wand, StatusColors.settingsPersonalization) },
            onClick = onClick,
        )
    }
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
        personalizationCard { onPersonalization(null) }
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
            personalizationCard { onSelect(null) }
        }
        matches.forEach { (item, title, _) ->
            settingsCard(item.name) {
                ArrowPreference(
                    title = title,
                    summary = personalization,
                    startAction = { SettingsItemIcon(item) },
                    onClick = { onSelect(item) },
                )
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
