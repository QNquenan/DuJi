package com.quenan.duji.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quenan.duji.R
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward

@Composable
internal fun SettingsPage(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    PageScaffold(
        title = stringResource(R.string.settings),
        navigationIcon = { BackNavigationIcon(onBack) },
    ) {
        emptyStateCard(R.string.settings_empty)
    }
}

@Composable
private fun BackNavigationIcon(onClick: () -> Unit) {
    TopBarIconButton(
        icon = MiuixIcons.Symbol.ChevronBackward,
        contentDescription = stringResource(R.string.back),
        onClick = onClick,
    )
}
