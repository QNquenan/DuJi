package com.quenan.duji.ui

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.quenan.duji.R
import com.quenan.duji.notification.CHECK_IN_CHANNEL
import com.quenan.duji.notification.TEST_CHANNEL
import com.quenan.duji.notification.TIMER_CHANNEL
import com.quenan.duji.notification.notificationsAllowed
import com.quenan.duji.notification.sendTestNotification
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class NotificationItem(@StringRes val title: Int) {
    MASTER(R.string.allow_notifications),
    LIVE(R.string.live_notifications),
    TEST(R.string.notification_test),
    CHECK_IN(R.string.check_in_reminder),
    TIME(R.string.reminder_time),
    SYSTEM(R.string.notification_permission),
    PROMOTED(R.string.promoted_notifications),
    EXACT(R.string.exact_alarm),
    BATTERY(R.string.battery_optimization),
    AUTOSTART(R.string.auto_start),
}

private enum class NotificationDialog { TIME, RATIONALE, SETTINGS }

@Composable
internal fun NotificationSettingsPage(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val settings = LocalAppSettings.current.notifications
    val scope = rememberCoroutineScope()
    var access by remember { mutableStateOf<NotificationAccess?>(null) }
    var dialog by rememberSaveable { mutableStateOf<NotificationDialog?>(null) }
    var enableOnReturn by rememberSaveable { mutableStateOf(false) }
    val permission = Manifest.permission.POST_NOTIFICATIONS
    fun setEnabled(enabled: Boolean) = viewModel.updateNotifications { it.copy(enabled = enabled) }
    fun refreshAccess() {
        scope.launch { access = context.readNotificationAccess() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (enableOnReturn) {
            enableOnReturn = false
            if (context.notificationsAllowed()) setEnabled(true)
        }
        refreshAccess()
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) setEnabled(true)
        else if (activity?.shouldShowRequestPermissionRationale(permission) == false) {
            dialog = NotificationDialog.SETTINGS
        }
        refreshAccess()
    }
    val initialPermission = remember(context) { context.notificationsAllowed() }
    val enabled = settings.enabled && (access?.allowed ?: initialPermission)
    PageScaffold(
        title = stringResource(R.string.notifications),
        navigationIcon = { BackNavigationIcon(onBack) },
        topLayer = { backdrop ->
            dialog?.let { current ->
                var show by remember(current) { mutableStateOf(true) }
                if (current == NotificationDialog.TIME) {
                    DayTimePicker(
                        show = show,
                        backdrop = backdrop,
                        initialMinutes = settings.checkInMinutes,
                        onDismiss = { show = false },
                        onDismissFinished = { dialog = null },
                        onConfirm = { minutes ->
                            viewModel.updateNotifications { it.copy(checkInMinutes = minutes) }
                            show = false
                        },
                    )
                } else {
                    val rationale = current == NotificationDialog.RATIONALE
                    var confirmed by remember(current) { mutableStateOf(false) }
                    GlassDialog(
                        show = show,
                        backdrop = backdrop,
                        title = stringResource(R.string.allow_notifications),
                        summary = stringResource(
                            if (rationale) R.string.notification_reason else R.string.notification_open_settings,
                        ),
                        onDismissRequest = { show = false },
                        onDismissFinished = {
                            dialog = null
                            if (confirmed) {
                                if (rationale) request.launch(permission)
                                else {
                                    enableOnReturn = true
                                    context.openNotificationSettings()
                                }
                            }
                        },
                    ) {
                        DayDialogActions(
                            onCancel = { show = false },
                            onConfirm = {
                                confirmed = true
                                show = false
                            },
                        )
                    }
                }
            }
        },
    ) {
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        groupedCardItems(listOf(
            DayCardItem(NotificationItem.MASTER.name) {
                SwitchPreference(
                    title = stringResource(R.string.allow_notifications),
                    checked = enabled,
                    onCheckedChange = { want ->
                        when {
                            !want || context.notificationsAllowed() -> setEnabled(want)
                            activity?.shouldShowRequestPermissionRationale(permission) == true ->
                                dialog = NotificationDialog.RATIONALE
                            else -> request.launch(permission)
                        }
                    },
                )
            },
        ))
        groupedCardItems(listOf(
            DayCardItem(NotificationItem.LIVE.name) {
                val status = access
                val reason = when {
                    Build.VERSION.SDK_INT < 36 -> R.string.live_notifications_unsupported
                    status == null || !enabled -> null
                    TIMER_CHANNEL in status.blockedChannels -> R.string.live_notifications_channel_off
                    !status.promoted -> R.string.live_notifications_unavailable
                    else -> null
                }
                val available = enabled && status != null && reason == null
                SwitchPreference(
                    title = stringResource(R.string.live_notifications),
                    summary = reason?.let { stringResource(it) },
                    summaryColor = BasicComponentDefaults.summaryColor(
                        color = StatusColors.danger(), disabledColor = StatusColors.danger(),
                    ),
                    checked = available && settings.live,
                    enabled = available,
                    onCheckedChange = { live -> viewModel.updateNotifications { it.copy(live = live) } },
                )
            },
            DayCardItem(NotificationItem.CHECK_IN.name) {
                SwitchPreference(
                    title = stringResource(R.string.check_in_reminder),
                    checked = settings.checkIn,
                    enabled = enabled,
                    onCheckedChange = { value -> viewModel.updateNotifications { it.copy(checkIn = value) } },
                )
            },
            DayCardItem(NotificationItem.TIME.name) {
                val minutes = settings.checkInMinutes
                DayValueRow(
                    title = stringResource(R.string.reminder_time),
                    value = "%02d:%02d".format(minutes / 60, minutes % 60),
                    enabled = enabled && settings.checkIn,
                    onClick = { dialog = NotificationDialog.TIME },
                )
            },
        ))
        notificationAccessRows(context, access, enabled && settings.checkIn)
        item(key = NotificationItem.TEST.name) {
            TestNotificationAction(enabled)
        }
    }
}

@Composable
private fun TestNotificationAction(enabled: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sent by remember { mutableStateOf(false) }
    LaunchedEffect(sent) {
        if (sent) {
            delay(2500)
            sent = false
        }
    }
    TextButton(
        text = stringResource(if (sent && enabled) R.string.notification_sent else R.string.send_test_notification),
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal),
        colors = ButtonDefaults.textButtonColorsPrimary(),
        enabled = enabled && !sent,
        onClick = {
            scope.launch { sent = context.tryTestNotification() }
        },
    )
}

internal suspend fun Context.tryTestNotification(): Boolean {
    val sent = withContext(Dispatchers.IO) { sendTestNotification() }
    if (!sent) openNotificationSettings(channel = TEST_CHANNEL.takeIf { notificationsAllowed() })
    return sent
}

internal fun notificationPermissionItems(
    context: Context,
    access: NotificationAccess?,
    remind: Boolean = false,
) = buildList {
    add(accessRow(NotificationItem.SYSTEM, access?.allowed) { context.openNotificationSettings() })
    if (Build.VERSION.SDK_INT >= 36) {
        add(accessRow(NotificationItem.PROMOTED, access?.promoted) {
            context.openNotificationSettings(promoted = true)
        })
    }
    add(accessRow(
        NotificationItem.EXACT, access?.exact,
        summary = R.string.check_in_may_delay.takeIf { remind && access?.exact == false },
    ) { context.openExactAlarmSettings() })
}

internal fun backgroundAccessItems(context: Context, access: NotificationAccess?) = listOf(
    accessRow(
        NotificationItem.BATTERY, access?.unrestricted,
        positive = R.string.battery_unrestricted, negative = R.string.battery_optimized,
    ) { context.openBatterySettings() },
    DayCardItem(NotificationItem.AUTOSTART.name) {
        ArrowPreference(
            title = stringResource(R.string.auto_start),
            endActions = { AccessLabel(R.string.check_manually, false) },
            onClick = { context.openAutoStartSettings() },
        )
    },
)

private fun LazyListScope.notificationAccessRows(context: Context, access: NotificationAccess?, remind: Boolean) {
    groupedCardItems(buildList {
        addAll(notificationPermissionItems(context, access, remind))
        for (channel in access?.blockedChannels.orEmpty()) {
            val title = when (channel) {
                TEST_CHANNEL -> R.string.notification_test
                CHECK_IN_CHANNEL -> R.string.check_in_reminder
                else -> R.string.pomodoro
            }
            add(DayCardItem(channel) {
                ArrowPreference(
                    title = stringResource(R.string.notification_channel, stringResource(title)),
                    endActions = { AccessLabel(R.string.notification_blocked, true) },
                    onClick = { context.openNotificationSettings(channel) },
                )
            })
        }
    })
    groupedCardItems(backgroundAccessItems(context, access))
}

private fun accessRow(
    item: NotificationItem,
    allowed: Boolean?,
    @StringRes positive: Int = R.string.notification_allowed,
    @StringRes negative: Int = R.string.notification_not_allowed,
    @StringRes summary: Int? = null,
    onClick: () -> Unit,
) = DayCardItem(item.name) {
    ArrowPreference(
        title = stringResource(item.title),
        summary = summary?.let { stringResource(it) },
        endActions = { if (allowed != null) AccessLabel(if (allowed) positive else negative, !allowed) },
        onClick = onClick,
    )
}

@Composable
private fun AccessLabel(@StringRes text: Int, actionable: Boolean) {
    Text(
        text = stringResource(text),
        style = MiuixTheme.textStyles.body2,
        color = if (actionable) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantActions,
    )
}
