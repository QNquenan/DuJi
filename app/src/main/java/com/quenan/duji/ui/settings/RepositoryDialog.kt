package com.quenan.duji.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.data.update.UpdateSource
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun RepositoryDialog(show: Boolean, backdrop: Backdrop?, openLink: (String) -> Unit, onDismiss: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    GlassDialog(
        title = stringResource(R.string.about_repository),
        show = show,
        backdrop = backdrop,
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(top = UiSpacing.inlineGap),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                for (source in listOf(UpdateSource.GITHUB, UpdateSource.GITEE)) {
                    val github = source == UpdateSource.GITHUB
                    Column(
                        modifier = Modifier.squircleSurface(Color.Transparent, UiSpacing.aboutRepoCorner)
                            .clickable(role = Role.Button) {
                                haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                val repository = source.repository.ifBlank { "QNquenan/DuJi" }
                                openLink("https://${source.host}/$repository")
                            }
                            .padding(horizontal = UiSpacing.section, vertical = UiSpacing.itemGap),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            painter = painterResource(if (github) R.drawable.ic_github else R.drawable.ic_gitee),
                            tint = if (github) MiuixTheme.colorScheme.onSurface else Color.Unspecified,
                            contentDescription = null,
                            modifier = Modifier.size(UiSpacing.aboutRepoIcon),
                        )
                        Spacer(Modifier.height(UiSpacing.inlineGap))
                        Text(if (github) "GitHub" else "Gitee", fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(UiSpacing.updateCardVertical))
            GlassDialogButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.about_done)) }
        }
    }
}
