package com.quenan.duji.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.quenan.duji.MainActivity
import com.quenan.duji.R
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Alarm
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.VariableSymbolPainter

internal const val TIMER_CHANNEL = "pomodoro_timer"
internal const val CHECK_IN_CHANNEL = "check_in_reminders"
internal const val TEST_CHANNEL = "notification_test"
internal const val CHECK_IN_ID = 3
internal const val TEST_ID = 4

internal fun Context.notificationsAllowed() =
    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
        NotificationManagerCompat.from(this).areNotificationsEnabled()

internal fun NotificationManagerCompat.channelEnabled(id: String) =
    getNotificationChannel(id)?.importance != NotificationManager.IMPORTANCE_NONE

internal fun NotificationManagerCompat.promotedAllowed(): Boolean {
    if (Build.VERSION.SDK_INT < 36) return false
    return try {
        canPostPromotedNotifications()
    } catch (_: UnsupportedOperationException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal fun Context.sendTestNotification() = postNotification(
    TEST_CHANNEL, TEST_ID, R.string.notification_test, getString(R.string.notification_test_body),
    MiuixIcons.Symbol.Alarm,
)

internal fun Context.sendCheckInNotification(count: Int, timeout: Long) = postNotification(
    CHECK_IN_CHANNEL, CHECK_IN_ID, R.string.check_in_reminder,
    resources.getQuantityString(R.plurals.pending_check_ins, count, count), MiuixIcons.Symbol.Ok,
    MainActivity.OPEN_CHECK_IN, timeout,
)

private fun Context.postNotification(
    channel: String,
    id: Int,
    title: Int,
    message: String,
    icon: VariableSymbol,
    action: String? = null,
    timeout: Long = 0L,
): Boolean {
    val manager = NotificationManagerCompat.from(this)
    if (!notificationsAllowed() || !manager.channelEnabled(channel)) return false
    val name = getString(title)
    val intent = Intent(this, MainActivity::class.java).apply {
        this.action = action
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    return try {
        manager.createNotificationChannel(NotificationChannel(channel, name, NotificationManager.IMPORTANCE_DEFAULT))
        val notification = NotificationCompat.Builder(this, channel)
            .setSmallIcon(notificationIcon(this, icon))
            .setContentTitle(name)
            .setContentText(message)
            .setContentIntent(PendingIntent.getActivity(this, id, intent, PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .setTimeoutAfter(timeout)
            .build()
        manager.notify(id, notification)
        true
    } catch (_: SecurityException) {
        false
    }
}

internal fun notificationIcon(context: Context, symbol: VariableSymbol): IconCompat {
    val density = Density(context)
    val pixels = (24 * density.density).toInt()
    val bitmap = ImageBitmap(pixels, pixels)
    val size = Size(pixels.toFloat(), pixels.toFloat())
    val painter = VariableSymbolPainter(symbol, size.width)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), size) {
        with(painter) { draw(size, colorFilter = ColorFilter.tint(Color.White)) }
    }
    return IconCompat.createWithBitmap(bitmap.asAndroidBitmap())
}
