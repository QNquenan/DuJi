package com.quenan.duji.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.update.UpdateRepository
import com.quenan.duji.data.update.UpdateSource
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
internal fun UpdatePreferencesPage(updates: UpdateRepository, onBack: () -> Unit) {
    val state by updates.state.collectAsStateWithLifecycle()
    val options = state.options
    val enabled = !state.busy
    val backdrop = rememberBlurBackdrop()
    PageScaffold(
        title = stringResource(R.string.update_preferences),
        navigationIcon = { BackNavigationIcon(onBack) },
        backdrop = backdrop,
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        groupedCardItems(listOf(
            DayCardItem("channel") {
                GlassDropdownPreference(
                    title = stringResource(R.string.update_channel),
                    items = listOf(stringResource(R.string.update_stable), "Beta"),
                    selectedIndex = if (options.beta) 1 else 0,
                    onSelectedIndexChange = { index -> updates.configure { it.copy(beta = index == 1) } },
                    enabled = enabled,
                    backdrop = backdrop,
                )
            },
            DayCardItem("source") {
                GlassDropdownPreference(
                    title = stringResource(R.string.update_source),
                    summary = if (options.beta) stringResource(R.string.update_beta_source) else null,
                    items = listOf("Gitee", "GitHub"),
                    selectedIndex = options.effectiveSource.ordinal,
                    onSelectedIndexChange = { index -> updates.configure { it.copy(source = UpdateSource.entries[index]) } },
                    enabled = enabled && !options.beta,
                    backdrop = backdrop,
                )
            },
        ))
        groupedCardItems(listOf(
            DayCardItem("auto_check") {
                SwitchPreference(
                    title = stringResource(R.string.update_auto),
                    checked = options.automatic,
                    enabled = enabled,
                    onCheckedChange = { value -> updates.configure { it.copy(automatic = value) } },
                )
            },
            DayCardItem("reminder") {
                SwitchPreference(
                    title = stringResource(R.string.update_remind),
                    checked = options.remind,
                    enabled = enabled,
                    onCheckedChange = { value -> updates.configure { it.copy(remind = value) } },
                )
            },
        ))
    }
}
