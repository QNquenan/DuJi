package com.quenan.duji.data.day

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal data class DayEnvironment(val today: LocalDate, val zone: ZoneId) {
    companion object {
        fun current(): DayEnvironment {
            val zone = ZoneId.systemDefault()
            return DayEnvironment(LocalDate.now(zone), zone)
        }
    }
}

internal class DayTimeSource(context: Context) {
    private val appContext = context.applicationContext

    fun observe(): Flow<DayEnvironment> = callbackFlow {
        val changes = Channel<Unit>(Channel.CONFLATED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                changes.trySend(Unit)
            }
        }
        appContext.registerReceiver(
            receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
            Context.RECEIVER_NOT_EXPORTED,
        )
        val ticker = launch {
            while (isActive) {
                val now = ZonedDateTime.now()
                send(DayEnvironment(now.toLocalDate(), now.zone))
                val nextDay = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                val waitMillis = Duration.between(now, nextDay).toMillis().coerceAtLeast(1_000)
                withTimeoutOrNull(waitMillis) { changes.receive() }
            }
        }
        awaitClose {
            appContext.unregisterReceiver(receiver)
            ticker.cancel()
            changes.close()
        }
    }.distinctUntilChanged()
}
