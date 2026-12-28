package com.quenan.duji.ui

import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.quenan.duji.R
import com.quenan.duji.notification.CHECK_IN_CHANNEL
import com.quenan.duji.notification.TEST_CHANNEL
import com.quenan.duji.notification.TIMER_CHANNEL
import com.quenan.duji.notification.channelEnabled
import com.quenan.duji.notification.notificationsAllowed
import com.quenan.duji.notification.promotedAllowed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class NotificationAccess(
    val allowed: Boolean,
    val promoted: Boolean,
    val exact: Boolean,
    val unrestricted: Boolean,
    val blockedChannels: List<String>,
)

internal suspend fun Context.readNotificationAccess(): NotificationAccess = withContext(Dispatchers.IO) {
    val manager = NotificationManagerCompat.from(this@readNotificationAccess)
    NotificationAccess(
        allowed = notificationsAllowed(),
        promoted = manager.promotedAllowed(),
        exact = getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true,
        unrestricted = getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(packageName) == true,
        blockedChannels = listOf(TIMER_CHANNEL, CHECK_IN_CHANNEL, TEST_CHANNEL).filterNot(manager::channelEnabled),
    )
}

internal fun Context.openNotificationSettings(channel: String? = null, promoted: Boolean = false) {
    fun appSettings(action: String) = Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    val target = when {
        channel != null -> appSettings(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_CHANNEL_ID, channel)
        promoted && Build.VERSION.SDK_INT >= 36 -> appSettings(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
        else -> null
    }
    launchSettings(target, appSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS))
}

internal fun Context.openExactAlarmSettings() {
    launchSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri()))
}

internal fun Context.openBatterySettings() {
    launchSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
}

internal fun Context.openAutoStartSettings() {
    val target = when (Build.MANUFACTURER.lowercase()) {
        "xiaomi", "redmi", "poco" -> Intent().setClassName(
            "com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity",
        )
        "huawei", "honor" -> Intent().setClassName(
            "com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        )
        "oppo", "realme", "oneplus" -> Intent().setClassName(
            "com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity",
        )
        "vivo", "iqoo" -> Intent().setClassName(
            "com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
        )
        else -> null
    }
    launchSettings(target)
}

private fun Context.packageUri() = Uri.fromParts("package", packageName, null)

private fun Context.launchSettings(vararg options: Intent?) {
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri())
    for (intent in options.filterNotNull() + details) {
        try {
            startActivity(intent)
            return
        } catch (_: ActivityNotFoundException) {
            continue
        } catch (_: SecurityException) {
            continue
        }
    }
    showToast(getString(R.string.notification_settings_unavailable))
}
