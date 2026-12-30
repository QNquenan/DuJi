package com.quenan.duji

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.ui.DujiApp
import com.quenan.duji.ui.StartupTransition
import com.quenan.duji.widget.ITEM_ID

internal data class PageRequest(val page: HomePage, val itemId: Long? = null)

class MainActivity : ComponentActivity() {
    private var requestedPage by mutableStateOf<PageRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val startup = StartupTransition()
        splashScreen.setOnExitAnimationListener(startup)
        requestedPage = if (savedInstanceState == null) {
            intent.pageRequest()
        } else {
            val page = savedInstanceState.getString(REQUESTED_PAGE)
            HomePage.entries.firstOrNull { it.name == page }?.let {
                PageRequest(it, savedInstanceState.getLong(ITEM_ID).takeIf { id -> id > 0 })
            }
        }
        enableEdgeToEdge()
        setContent {
            startup.Content {
                DujiApp(
                    container = (application as DujiApplication).container,
                    requestedPage = requestedPage,
                    onPageOpened = { requestedPage = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.pageRequest()?.let { requestedPage = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(REQUESTED_PAGE, requestedPage?.page?.name)
        requestedPage?.itemId?.let { outState.putLong(ITEM_ID, it) }
        super.onSaveInstanceState(outState)
    }

    private fun Intent.pageRequest(): PageRequest? {
        val page = when (action) {
            OPEN_POMODORO -> HomePage.POMODORO
            OPEN_CHECK_IN -> HomePage.CHECK_IN
            OPEN_DAY -> HomePage.THOSE_DAYS
            OPEN_PERSON -> HomePage.PEOPLE
            else -> return null
        }
        return PageRequest(page, getLongExtra(ITEM_ID, 0).takeIf { it > 0 })
    }

    internal companion object {
        private const val REQUESTED_PAGE = "requested_page"
        const val OPEN_POMODORO = "com.quenan.duji.OPEN_POMODORO"
        const val OPEN_CHECK_IN = "com.quenan.duji.OPEN_CHECK_IN"
        const val OPEN_DAY = "com.quenan.duji.OPEN_DAY"
        const val OPEN_PERSON = "com.quenan.duji.OPEN_PERSON"
    }
}
