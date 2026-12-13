package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quenan.duji.R
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Settings

@Composable
internal fun SettingsPage(onBack: () -> Unit) {
    PageScaffold(
        title = stringResource(R.string.settings),
        navigationIcon = { BackNavigationIcon(onBack) },
    ) {
        emptyState(
            title = R.string.settings_empty,
            description = R.string.settings_empty_description,
            icon = MiuixIcons.Symbol.Settings,
        )
    }
}
