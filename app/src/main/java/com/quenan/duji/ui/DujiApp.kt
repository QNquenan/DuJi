package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DujiApp() {
    MiuixTheme {
        var settingsOpen by rememberSaveable { mutableStateOf(false) }
        val pageState = rememberSaveableStateHolder()
        if (settingsOpen) {
            SettingsPage(onBack = { settingsOpen = false })
        } else {
            pageState.SaveableStateProvider("main") {
                MainPage(onOpenSettings = { settingsOpen = true })
            }
        }
    }
}
