package com.quenan.duji.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import com.quenan.duji.widget.WidgetPreview
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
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

@Composable
internal fun SettingsPage(
    onBack: () -> Unit,
    onNotifications: () -> Unit,
    onWidgets: () -> Unit,
    onImportExport: () -> Unit,
    onUpdates: () -> Unit,
    onAbout: () -> Unit,
    onDeveloperOptions: () -> Unit,
    onPersonalization: (PersonalizationItem?) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    PageScaffold(
        title = stringResource(R.string.settings),
        navigationIcon = { BackNavigationIcon(onBack) },
        searchLabel = stringResource(R.string.search_settings),
        searchExpanded = expanded,
        onSearchExpandedChange = { expanded = it },
        searchContent = { query, padding, state, behavior ->
            SettingsSearchResults(query, padding, state, behavior, onNotifications = {
                expanded = false
                onNotifications()
            }, onWidgets = {
                expanded = false
                onWidgets()
            }, onImportExport = {
                expanded = false
                onImportExport()
            }, onUpdates = {
                expanded = false
                onUpdates()
            }, onAbout = {
                expanded = false
                onAbout()
            }, onDeveloperOptions = {
                expanded = false
                onDeveloperOptions()
            }) {
                expanded = false
                onPersonalization(it)
            }
        },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        groupedCardItems(listOf(
            settingsItem(
                "notifications", R.string.notifications, R.drawable.kubai_mono_bell,
                StatusColors.settingsNotifications, onNotifications,
            ),
            settingsItem("widgets", R.string.widgets, R.drawable.kubai_mono_layout_dashboard, StatusColors.settingsWidgets, onWidgets),
        ))
        groupedCardItems(listOf(
            settingsItem("personalization", R.string.personalization, R.drawable.kubai_mono_wand, StatusColors.settingsPersonalization) {
                onPersonalization(null)
            },
            settingsItem(
                "import_export", R.string.import_export, R.drawable.kubai_mono_arrow_left_right,
                StatusColors.settingsImportExport, onImportExport,
            ),
        ))
        groupedCardItems(listOf(
            settingsItem(
                "updates", R.string.updates, R.drawable.kubai_mono_circle_arrow_up,
                StatusColors.settingsUpdates, onUpdates,
            ),
            settingsItem("about_app", R.string.about_app, R.drawable.kubai_mono_info, StatusColors.settingsAboutApp, onAbout),
        ))
        groupedCardItems(listOf(
            settingsItem(
                "developer_options", R.string.developer_options, R.drawable.kubai_mono_code,
                StatusColors.settingsDeveloperOptions, onDeveloperOptions,
            ),
        ))
    }
}

private fun settingsItem(
    key: String,
    @StringRes title: Int,
    @DrawableRes icon: Int,
    background: Color,
    onClick: () -> Unit,
) = DayCardItem(key) {
    ArrowPreference(
        title = stringResource(title),
        startAction = { SettingsItemIcon(icon, background) },
        onClick = onClick,
    )
}

@Composable
private fun SettingsSearchResults(
    query: String,
    padding: PaddingValues,
    state: LazyListState,
    behavior: ScrollBehavior,
    onNotifications: () -> Unit,
    onWidgets: () -> Unit,
    onImportExport: () -> Unit,
    onUpdates: () -> Unit,
    onAbout: () -> Unit,
    onDeveloperOptions: () -> Unit,
    onSelect: (PersonalizationItem?) -> Unit,
) {
    val entries = PersonalizationItem.entries.map {
        Triple(it, stringResource(it.title), stringResource(it.summary))
    }
    val personalization = stringResource(R.string.personalization)
    val notifications = stringResource(R.string.notifications)
    val notificationTerms = NotificationItem.entries.map { stringResource(it.title) }.joinToString(" ")
    val widgets = stringResource(R.string.widgets)
    val widgetTerms = WidgetPreview.entries.map { stringResource(it.title) }.joinToString(" ")
    val importExport = stringResource(R.string.import_export)
    val updates = stringResource(R.string.updates)
    val about = stringResource(R.string.about_app)
    val developerOptions = stringResource(R.string.developer_options)
    val developerTerms = listOf(
        developerOptions, stringResource(R.string.reset_onboarding), stringResource(R.string.notification_test),
        stringResource(R.string.update_dialog_test), stringResource(R.string.update_download_test),
    ).joinToString(" ")
    val aboutTerms = listOf(
        about, stringResource(R.string.about_language), stringResource(R.string.about_repository),
        stringResource(R.string.about_license), stringResource(R.string.about_privacy),
        stringResource(R.string.about_revoke), stringResource(R.string.about_thanks), "GitHub Gitee MIT",
    ).joinToString(" ")
    val updateTerms = listOf(
        updates, stringResource(R.string.check_for_updates), stringResource(R.string.update_changelog),
        stringResource(R.string.update_preferences),
    ).joinToString(" ")
    val backupTerms = listOf(
        importExport, stringResource(R.string.backup_import), stringResource(R.string.backup_export),
        stringResource(R.string.backup_import_json), stringResource(R.string.backup_import_zip),
        stringResource(R.string.backup_export_json), stringResource(R.string.backup_export_zip),
    ).joinToString(" ")
    val terms = remember(query) { query.trim().split(Regex("\\s+")).filter(String::isNotBlank) }
    val showNotifications = terms.all { "$notifications $notificationTerms".contains(it, ignoreCase = true) }
    val showWidgets = terms.all { "$widgets $widgetTerms".contains(it, ignoreCase = true) }
    val showImportExport = terms.all { backupTerms.contains(it, ignoreCase = true) }
    val showUpdates = terms.all { updateTerms.contains(it, ignoreCase = true) }
    val showAbout = terms.all { aboutTerms.contains(it, ignoreCase = true) }
    val showDeveloperOptions = terms.all { developerTerms.contains(it, ignoreCase = true) }
    val matches = remember(terms, entries, personalization) {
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
        if (showNotifications) {
            settingsCard("notifications") {
                ArrowPreference(title = notifications, onClick = onNotifications)
            }
        }
        if (showWidgets) {
            settingsCard("widgets") {
                ArrowPreference(title = widgets, onClick = onWidgets)
            }
        }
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
        if (showImportExport) {
            settingsCard("import_export") {
                ArrowPreference(title = importExport, onClick = onImportExport)
            }
        }
        if (showUpdates) {
            settingsCard("updates") {
                ArrowPreference(title = updates, onClick = onUpdates)
            }
        }
        if (showAbout) {
            settingsCard("about_app") {
                ArrowPreference(title = about, onClick = onAbout)
            }
        }
        if (showDeveloperOptions) {
            settingsCard("developer_options") {
                ArrowPreference(title = developerOptions, onClick = onDeveloperOptions)
            }
        }
        if (matches.isEmpty() && !showNotifications && !showWidgets && !showImportExport &&
            !showUpdates && !showAbout && !showDeveloperOptions
        ) {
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
