package com.quenan.duji.data.update

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Binder
import android.os.IBinder
import android.os.ParcelFileDescriptor
import androidx.annotation.Keep
import com.quenan.duji.BuildConfig
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

internal suspend fun tryAuthorizedInstall(context: Context, file: File): Boolean {
    if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return false
    val service = CompletableDeferred<IUpdateInstaller?>()
    val args = Shizuku.UserServiceArgs(ComponentName(context, ShizukuUpdateInstaller::class.java))
        .daemon(false).processNameSuffix("update").version(BuildConfig.VERSION_CODE)
    val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            service.complete(IUpdateInstaller.Stub.asInterface(binder))
        }

        override fun onServiceDisconnected(name: ComponentName) {
            service.complete(null)
        }
    }
    try {
        Shizuku.bindUserService(args, connection)
        val installer = withTimeoutOrNull(4_000) { service.await() } ?: return false
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { installer.install(it) }
    } finally {
        Shizuku.unbindUserService(args, connection, true)
    }
}

@Keep
class ShizukuUpdateInstaller(context: Context) : IUpdateInstaller.Stub() {
    private val appUid = context.packageManager.getPackageUid(BuildConfig.APPLICATION_ID, 0)

    override fun install(apk: ParcelFileDescriptor): Boolean {
        ParcelFileDescriptor.AutoCloseInputStream(apk).use { input ->
            if (Binder.getCallingUid() != appUid || apk.statSize <= 0) return false
            val process = ProcessBuilder(
                "/system/bin/pm", "install", "-r", "--user", "current", "--pkg", BuildConfig.APPLICATION_ID,
                "-S", apk.statSize.toString(), "-",
            ).redirectErrorStream(true).start()
            try {
                process.outputStream.use { input.copyTo(it) }
                return process.waitFor(45, TimeUnit.SECONDS) && process.exitValue() == 0
            } finally {
                process.destroy()
            }
        }
    }

    override fun destroy() { kotlin.system.exitProcess(0) }
}
