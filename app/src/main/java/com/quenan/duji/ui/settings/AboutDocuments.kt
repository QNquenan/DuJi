package com.quenan.duji.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LicensePage(onBack: () -> Unit) {
    val resources = LocalResources.current
    val license by produceState("", resources) {
        value = withContext(Dispatchers.IO) {
            resources.openRawResource(R.raw.duji_license).bufferedReader().use { it.readText() }
        }
    }
    PageScaffold(
        title = stringResource(R.string.about_license),
        navigationIcon = { BackNavigationIcon(onBack) },
    ) {
        item(key = "gap", contentType = "space") { Spacer(Modifier.height(UiSpacing.cardGap)) }
        settingsCard("license") {
            SelectionContainer(Modifier.padding(UiSpacing.cardContent)) {
                Text(text = license, fontSize = 15.sp, lineHeight = 23.sp)
            }
        }
    }
}

@Composable
internal fun PrivacyPage(onBack: () -> Unit) {
    PageScaffold(
        title = stringResource(R.string.about_privacy),
        navigationIcon = { BackNavigationIcon(onBack) },
    ) {
        item(key = "gap", contentType = "space") { Spacer(Modifier.height(UiSpacing.cardGap)) }
        for ((heading, body) in privacySections) {
            settingsCard("privacy-$heading") {
                Column(Modifier.padding(UiSpacing.cardContent)) {
                    Text(text = stringResource(heading), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = stringResource(body),
                        modifier = Modifier.padding(top = UiSpacing.inlineGap),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                    )
                }
            }
        }
    }
}

private val privacySections = listOf(
    R.string.privacy_local_title to R.string.privacy_local_text,
    R.string.privacy_profiles_title to R.string.privacy_profiles_text,
    R.string.privacy_access_title to R.string.privacy_access_text,
    R.string.privacy_network_title to R.string.privacy_network_text,
    R.string.privacy_install_title to R.string.privacy_install_text,
    R.string.privacy_backup_title to R.string.privacy_backup_text,
    R.string.privacy_delete_title to R.string.privacy_delete_text,
)
