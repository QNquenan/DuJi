package com.quenan.duji

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.quenan.duji.ui.DujiApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        var deletedEventCount by mutableIntStateOf(0)
        val dayDetails = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) deletedEventCount++
        }
        setContent {
            DujiApp(
                container = (application as DujiApplication).container,
                onOpenSettings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                onOpenDay = { id ->
                    dayDetails.launch(Intent(this, DayDetailActivity::class.java).putExtra(DayDetailActivity.EXTRA_DAY_ID, id))
                },
                deletedEventCount = deletedEventCount,
            )
        }
    }
}
