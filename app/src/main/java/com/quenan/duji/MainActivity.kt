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

class MainActivity : ComponentActivity() {
    private var requestedPage by mutableStateOf<HomePage?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedPage = if (savedInstanceState == null) {
            intent.notificationPage()
        } else {
            val page = savedInstanceState.getString(REQUESTED_PAGE)
            HomePage.entries.firstOrNull { it.name == page }
        }
        enableEdgeToEdge()
        setContent {
            DujiApp(
                container = (application as DujiApplication).container,
                requestedPage = requestedPage,
                onPageOpened = { requestedPage = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.notificationPage()?.let { requestedPage = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(REQUESTED_PAGE, requestedPage?.name)
        super.onSaveInstanceState(outState)
    }

    private fun Intent.notificationPage() = when (action) {
        OPEN_POMODORO -> HomePage.POMODORO
        OPEN_CHECK_IN -> HomePage.CHECK_IN
        else -> null
    }

    internal companion object {
        private const val REQUESTED_PAGE = "requested_page"
        const val OPEN_POMODORO = "com.quenan.duji.OPEN_POMODORO"
        const val OPEN_CHECK_IN = "com.quenan.duji.OPEN_CHECK_IN"
    }
}
