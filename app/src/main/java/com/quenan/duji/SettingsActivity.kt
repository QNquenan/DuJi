package com.quenan.duji

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.quenan.duji.ui.SettingsPage
import com.quenan.duji.ui.DujiTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DujiTheme((application as DujiApplication).container.settings) {
                SettingsPage(onBack = ::finish)
            }
        }
    }
}
