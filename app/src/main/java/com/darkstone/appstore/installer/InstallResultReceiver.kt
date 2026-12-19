package com.darkstone.appstore.installer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast
import com.darkstone.appstore.notifications.StoreNotifier

/**
 * [PackageInstaller] oturumunun sonucunu alır; yalnızca hata durumunda
 * kullanıcıya geri bildirim gösterir. Başarılı kurulumda sistemin
 * ACTION_PACKAGE_ADDED yayını zaten durumu tazeler.
 */
class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )

        // Sistem kurulum onayı istiyor: onay ekranını bizim açmamız gerekir.
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirmationIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_INTENT)
            }
            runCatching {
                confirmationIntent?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                }
            }.onFailure {
                Toast.makeText(
                    context,
                    "Kurulum onay ekranı açılamadı",
                    Toast.LENGTH_LONG
                ).show()
            }
            return
        }

        if (status == PackageInstaller.STATUS_SUCCESS) return

        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val reason = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> "Kurulum onayı bekleniyor"
            PackageInstaller.STATUS_FAILURE_ABORTED -> "Kurulum iptal edildi"
            PackageInstaller.STATUS_FAILURE_BLOCKED -> "Kurulum engellendi"
            PackageInstaller.STATUS_FAILURE_CONFLICT -> "Paket çakışması (imza uyuşmuyor olabilir)"
            PackageInstaller.STATUS_FAILURE_INVALID -> "APK geçersiz"
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK bu cihazla uyumlu değil"
            PackageInstaller.STATUS_FAILURE_STORAGE -> "Yeterli depolama yok"
            else -> "Kurulum başarısız"
        }
        Toast.makeText(
            context,
            if (message.isNullOrBlank()) reason else "$reason: $message",
            Toast.LENGTH_LONG
        ).show()
        StoreNotifier(context).notifyError(
            title = "Kurulum tamamlanamadı",
            message = if (message.isNullOrBlank()) reason else "$reason: $message"
        )
    }
}
