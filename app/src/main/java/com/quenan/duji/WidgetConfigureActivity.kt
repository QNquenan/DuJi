package com.quenan.duji

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quenan.duji.ui.DujiTheme
import com.quenan.duji.ui.LocalAppSettings
import com.quenan.duji.ui.SettingsViewModel
import com.quenan.duji.ui.WidgetSelectionPage
import com.quenan.duji.ui.showToast
import com.quenan.duji.widget.WidgetPreview

class WidgetConfigureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(RESULT_CANCELED, result)
        val container = (application as DujiApplication).container
        val style = container.widgets.styleFor(id)
        if (style == null || style == WidgetPreview.Pomodoro) {
            finish()
            return
        }
        enableEdgeToEdge()
        val factory = viewModelFactory { initializer { SettingsViewModel(container.settings) } }
        setContent {
            DujiTheme(viewModel(factory = factory), systemBarAppearance = null) {
                if (!LocalAppSettings.current.onboardingCompleted) {
                    LaunchedEffect(Unit) {
                        showToast(getString(R.string.onboarding_required))
                        finish()
                    }
                    return@DujiTheme
                }
                WidgetSelectionPage(
                    container, style, widgetId = id, onClose = ::finish,
                    onConfigured = {
                        setResult(RESULT_OK, result)
                        finish()
                    },
                )
            }
        }
    }
}
