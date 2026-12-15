package com.quenan.duji

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quenan.duji.ui.DujiTheme
import com.quenan.duji.ui.PersonalizationItem
import com.quenan.duji.ui.PersonalizationPage
import com.quenan.duji.ui.SettingsViewModel
import top.yukonga.miuix.kmp.basic.Scaffold

class PersonalizationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as DujiApplication).container.settings
        val target = PersonalizationItem.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_TARGET) }
        val factory = viewModelFactory { initializer { SettingsViewModel(repository) } }
        setContent {
            DujiTheme(repository) {
                Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0)) {
                    PersonalizationPage(
                        viewModel = viewModel(factory = factory),
                        target = target,
                        onBack = ::finish,
                    )
                }
            }
        }
    }

    internal companion object {
        const val EXTRA_TARGET = "personalization_target"
    }
}
