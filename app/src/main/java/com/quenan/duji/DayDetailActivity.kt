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
import com.quenan.duji.ui.DayDetailPage
import com.quenan.duji.ui.DayDetailViewModel
import com.quenan.duji.ui.DujiTheme
import top.yukonga.miuix.kmp.basic.Scaffold

class DayDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getLongExtra(EXTRA_DAY_ID, 0L)
        if (id <= 0L) {
            finish()
            return
        }
        enableEdgeToEdge()
        val container = (application as DujiApplication).container
        val factory = viewModelFactory {
            initializer { DayDetailViewModel(id, container.days, container.dayTime, container.dayBackgrounds) }
        }
        setContent {
            DujiTheme(container.settings) {
                Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0)) {
                    DayDetailPage(
                        viewModel = viewModel(factory = factory),
                        onBack = ::finish,
                        onDeleted = {
                            setResult(RESULT_OK)
                            finish()
                        },
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_DAY_ID = "day_id"
    }
}
