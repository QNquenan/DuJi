package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf

internal sealed interface DayRoute : NavKey {
    data object Home : DayRoute
    data class Detail(val id: Long) : DayRoute
}

private val DayBackStackSaver = listSaver<NavBackStack, Long>(
    save = { stack -> stack.map { if (it is DayRoute.Detail) it.id else 0L } },
    restore = { ids ->
        navBackStackOf(*ids.map { if (it == 0L) DayRoute.Home else DayRoute.Detail(it) }.toTypedArray())
    },
)

@Composable
internal fun rememberDayBackStack(): NavBackStack = rememberSaveable(saver = DayBackStackSaver) {
    navBackStackOf(DayRoute.Home)
}
