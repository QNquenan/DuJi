package com.quenan.duji

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.quenan.duji.ui.SettingsPage
import com.quenan.duji.ui.DujiTheme
import top.yukonga.miuix.kmp.basic.Scaffold

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val repository = (application as DujiApplication).container.settings
            DujiTheme(repository) {
                Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0)) {
                    SettingsPage(repository = repository, onBack = ::finish)
                }
            }
        }
    }
}
