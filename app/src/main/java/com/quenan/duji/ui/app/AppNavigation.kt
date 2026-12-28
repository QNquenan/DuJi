package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import com.quenan.duji.widget.WidgetPreview
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf

internal sealed interface AppRoute : NavKey {
    val savedKey: String

    data object Home : AppRoute {
        override val savedKey = "home"
    }

    data object Settings : AppRoute {
        override val savedKey = "settings"
    }

    data object Notifications : AppRoute {
        override val savedKey = "notifications"
    }

    data object Widgets : AppRoute {
        override val savedKey = "widgets"
    }

    data class WidgetSelection(val style: WidgetPreview) : AppRoute {
        override val savedKey = "widget:${style.name}"
    }

    data object FocusStats : AppRoute {
        override val savedKey = "focus-stats"
    }

    data class Personalization(val target: PersonalizationItem?) : AppRoute {
        override val savedKey = "personalization:${target?.name.orEmpty()}"
    }

    data class DayDetail(val id: Long) : AppRoute {
        override val savedKey = "day:$id"
    }

    data class PersonDetail(val id: Long) : AppRoute {
        override val savedKey = "person:$id"
    }
}

private val AppBackStackSaver = listSaver<NavBackStack, String>(
    save = { stack -> stack.map { (it as AppRoute).savedKey } },
    restore = { keys ->
        val routes = keys.map { key ->
            when {
                key == "home" -> AppRoute.Home
                key == "settings" -> AppRoute.Settings
                key == "notifications" -> AppRoute.Notifications
                key == "widgets" -> AppRoute.Widgets
                key.startsWith("widget:") -> WidgetPreview.entries
                    .firstOrNull { it != WidgetPreview.Pomodoro && it.name == key.substringAfter(':') }
                    ?.let(AppRoute::WidgetSelection)
                key == "focus-stats" -> AppRoute.FocusStats
                key == "personalization:" -> AppRoute.Personalization(null)
                key.startsWith("personalization:") -> PersonalizationItem.entries
                    .firstOrNull { it.name == key.substringAfter(':') }?.let(AppRoute::Personalization)
                key.startsWith("day:") -> key.substringAfter(':').toLongOrNull()
                    ?.takeIf { it > 0 }?.let(AppRoute::DayDetail)
                key.startsWith("person:") -> key.substringAfter(':').toLongOrNull()
                    ?.takeIf { it > 0 }?.let(AppRoute::PersonDetail)
                else -> null
            }
        }
        if (routes.firstOrNull() != AppRoute.Home || routes.any { it == null } || routes.distinct().size != routes.size) {
            null
        } else {
            navBackStackOf(*routes.filterNotNull().toTypedArray())
        }
    },
)

@Composable
internal fun rememberAppBackStack(): NavBackStack = rememberSaveable(saver = AppBackStackSaver) {
    navBackStackOf(AppRoute.Home)
}
