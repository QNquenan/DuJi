package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DujiApp(onOpenSettings: () -> Unit) {
    MiuixTheme {
        MainPage(onOpenSettings = onOpenSettings)
    }
}
