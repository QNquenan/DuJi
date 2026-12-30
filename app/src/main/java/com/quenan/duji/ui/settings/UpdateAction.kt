package com.quenan.duji.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.update.UpdateMessage
import com.quenan.duji.data.update.UpdateRepository
import com.quenan.duji.data.update.UpdateStage
import com.quenan.duji.data.update.UpdateState
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import java.io.File
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val UpdateMessage.label: Int
    get() = when (this) {
        UpdateMessage.NOT_CONFIGURED -> R.string.update_not_configured
        UpdateMessage.FAILED -> R.string.update_failed
        UpdateMessage.LATEST -> R.string.update_latest
        UpdateMessage.MISSING_APK -> R.string.update_missing
        UpdateMessage.INVALID_APK -> R.string.update_invalid
        UpdateMessage.DOWNLOAD_FAILED -> R.string.update_download_failed
        UpdateMessage.SAVE_FAILED -> R.string.update_save_failed
    }

@Composable
internal fun UpdateFeedback(updates: UpdateRepository) {
    val context = LocalContext.current
    LaunchedEffect(updates, context) {
        updates.check()
        updates.events.collect { message ->
            context.showToast(context.getString(message.label))
        }
    }
}

@Composable
internal fun downloadProgressText(progress: Int?): String = when (progress) {
    null -> stringResource(R.string.update_download)
    100 -> stringResource(R.string.update_verify)
    else -> stringResource(R.string.update_progress, progress)
}

@Composable
internal fun UpdateAction(
    updates: UpdateRepository, state: UpdateState, backdrop: Backdrop?, dark: Boolean, modifier: Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val progress by updates.progress.collectAsStateWithLifecycle()
    fun startInstaller(file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            context.startActivity(Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }.onFailure { context.showToast(context.getString(R.string.update_install_failed)) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (context.packageManager.canRequestPackageInstalls()) {
            scope.launch { updates.install(::startInstaller) }
        } else context.showToast(context.getString(R.string.update_allow))
    }
    val downloading = state.stage == UpdateStage.DOWNLOADING
    val label = when (state.stage) {
        UpdateStage.LOADING, UpdateStage.CHECKING -> stringResource(R.string.update_checking)
        UpdateStage.READY -> stringResource(R.string.update_install)
        UpdateStage.INSTALLING -> stringResource(R.string.update_installing)
        UpdateStage.DOWNLOADING -> downloadProgressText(progress)
        UpdateStage.IDLE -> stringResource(if (state.release != null) R.string.update_now else R.string.check_for_updates)
    }
    val primary = MiuixTheme.colorScheme.primary
    val active = state.release != null && !downloading && state.stage != UpdateStage.CHECKING
    Box(
        modifier.updateGlass(backdrop, StatusColors.updateActionFill(dark), if (dark) 0.55f else 0.65f)
            .squircleSurface(if (active) primary else androidx.compose.ui.graphics.Color.Transparent, UiSpacing.updateActionHeight / 2)
            .clickable(enabled = !state.busy, role = Role.Button) {
                when {
                    state.stage == UpdateStage.READY -> scope.launch {
                        updates.install { file ->
                            if (context.packageManager.canRequestPackageInstalls()) startInstaller(file)
                            else runCatching {
                                permission.launch(Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"),
                                ))
                            }.onFailure { context.showToast(context.getString(R.string.update_install_failed)) }
                        }
                    }
                    state.release != null -> updates.download()
                    else -> updates.check(manual = true)
                }
            }.drawWithContent {
                if (downloading) {
                    drawRect(primary.copy(alpha = 0.32f), size = Size(size.width * (progress ?: 0) / 100f, size.height))
                }
                drawContent()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label, fontSize = 17.sp, fontWeight = FontWeight.Medium,
            color = if (active) MiuixTheme.colorScheme.onPrimary else StatusColors.updateActionText(dark),
            maxLines = 1,
        )
    }
}
