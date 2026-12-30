package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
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

    data object ImportExport : AppRoute {
        override val savedKey = "import-export"
    }

    data object Updates : AppRoute {
        override val savedKey = "updates"
    }

    data object UpdatePreferences : AppRoute {
        override val savedKey = "update-preferences"
    }

    data object Changelog : AppRoute {
        override val savedKey = "changelog"
    }

    data object About : AppRoute {
        override val savedKey = "about"
    }

    data object DeveloperOptions : AppRoute {
        override val savedKey = "developer-options"
    }

    data object License : AppRoute {
        override val savedKey = "license"
    }

    data object Privacy : AppRoute {
        override val savedKey = "privacy"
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
        val routes = keys.dropLastWhile { it.startsWith("widget:") }.map { key ->
            when {
                key == "home" -> AppRoute.Home
                key == "settings" -> AppRoute.Settings
                key == "notifications" -> AppRoute.Notifications
                key == "widgets" -> AppRoute.Widgets
                key == "import-export" -> AppRoute.ImportExport
                key == "updates" -> AppRoute.Updates
                key == "update-preferences" -> AppRoute.UpdatePreferences
                key == "changelog" -> AppRoute.Changelog
                key == "about" -> AppRoute.About
                key == "developer-options" -> AppRoute.DeveloperOptions
                key == "license" -> AppRoute.License
                key == "privacy" -> AppRoute.Privacy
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
