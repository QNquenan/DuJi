package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quenan.duji.R

@Composable
internal fun SettingsPage(onBack: () -> Unit) {
    PageScaffold(
        title = stringResource(R.string.settings),
        navigationIcon = { BackNavigationIcon(onBack) },
    ) {
        emptyStateCard(R.string.settings_empty)
    }
}
