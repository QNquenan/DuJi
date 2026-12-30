package com.quenan.duji.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.quenan.duji.BuildConfig
import com.quenan.duji.R
import com.quenan.duji.data.update.UpdateRepository
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class DeveloperDialog { RESET, PREVIEW }

@Composable
internal fun DeveloperOptionsPage(
    updates: UpdateRepository,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onNotifications: () -> Unit,
    onUpdates: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notificationsEnabled = LocalAppSettings.current.notifications.enabled
    var dialog by rememberSaveable { mutableStateOf<DeveloperDialog?>(null) }
    var downloading by remember { mutableStateOf(false) }
    PageScaffold(
        title = stringResource(R.string.developer_options),
        navigationIcon = { BackNavigationIcon(onBack) },
        topBarBottomContent = { DeveloperWarning() },
        topLayer = { backdrop ->
            when (dialog) {
                DeveloperDialog.RESET -> OnboardingResetDialog(
                    backdrop, revoke = false, onDismiss = { dialog = null }, onConfirm = onReset,
                )
                DeveloperDialog.PREVIEW -> UpdateReminderDialog(
                    tag = stringResource(R.string.update_test_version, BuildConfig.VERSION_NAME),
                    notes = currentRelease?.let { stringArrayResource(it.changes).asList() }.orEmpty(),
                    backdrop = backdrop,
                ) { _, open ->
                    dialog = null
                    if (open) onUpdates()
                }
                null -> Unit
            }
            if (downloading) DownloadTestDialog(updates, backdrop) { downloading = false }
        },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        groupedCardItems(listOf(
            DayCardItem("reset") {
                BasicComponent(
                    title = stringResource(R.string.reset_onboarding),
                    onClick = { dialog = DeveloperDialog.RESET },
                )
            },
        ))
        groupedCardItems(listOf(
            DayCardItem("notification") {
                BasicComponent(
                    title = stringResource(R.string.notification_test),
                    onClick = {
                        if (!notificationsEnabled) onNotifications()
                        else scope.launch {
                            if (context.tryTestNotification()) {
                                context.showToast(context.getString(R.string.notification_sent))
                            }
                        }
                    },
                )
            },
            DayCardItem("update_dialog") {
                BasicComponent(
                    title = stringResource(R.string.update_dialog_test),
                    onClick = { dialog = DeveloperDialog.PREVIEW },
                )
            },
            DayCardItem("update_download") {
                BasicComponent(
                    title = stringResource(R.string.update_download_test),
                    onClick = { downloading = true },
                )
            },
        ))
    }
}

@Composable
private fun DeveloperWarning() {
    val danger = StatusColors.danger()
    Card(
        modifier = Modifier.fillMaxWidth().horizontalCutoutPadding()
            .padding(horizontal = UiSpacing.pageHorizontal).padding(top = UiSpacing.cardGap),
        insideMargin = PaddingValues(horizontal = UiSpacing.cardContent, vertical = UiSpacing.cardGap),
        colors = CardDefaults.defaultColors(
            color = danger.copy(alpha = 0.10f).compositeOver(MiuixTheme.colorScheme.surface),
            contentColor = danger,
        ),
    ) {
        Text(
            text = stringResource(R.string.developer_warning),
            style = MiuixTheme.textStyles.body2,
            color = danger,
        )
    }
}

@Composable
private fun DownloadTestDialog(updates: UpdateRepository, backdrop: Backdrop?, onDismiss: () -> Unit) {
    var show by remember { mutableStateOf(true) }
    var checking by remember { mutableStateOf(true) }
    var progress by remember { mutableStateOf<Int?>(null) }
    var result by remember { mutableStateOf<Int?>(null) }
    if (show) {
        LaunchedEffect(updates) {
            val failure = updates.testDownload {
                progress = it
                checking = false
            }
            result = failure?.label ?: R.string.update_download_verified
        }
    }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.update_download_test),
        summary = when (val message = result) {
            null -> if (checking) stringResource(R.string.update_checking) else downloadProgressText(progress)
            else -> stringResource(message)
        },
        onDismissRequest = { show = false },
        onDismissFinished = onDismiss,
    ) {
        GlassDialogButton(onClick = { show = false }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (result == null) R.string.cancel else R.string.about_done))
        }
    }
}

@Composable
internal fun OnboardingResetDialog(
    backdrop: Backdrop?,
    revoke: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var show by remember { mutableStateOf(true) }
    var confirmed by remember { mutableStateOf(false) }
    val action = stringResource(if (revoke) R.string.about_revoke else R.string.reset_onboarding)
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = action,
        summary = stringResource(if (revoke) R.string.revoke_consent_summary else R.string.reset_onboarding_summary),
        onDismissRequest = { show = false },
        onDismissFinished = {
            onDismiss()
            if (confirmed) onConfirm()
        },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(UiSpacing.itemGap)) {
            GlassDialogButton(onClick = { show = false }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.cancel))
            }
            GlassDialogButton(
                onClick = { confirmed = true; show = false },
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Destructive,
            ) {
                Text(action, color = StatusColors.danger())
            }
        }
    }
}
