package com.darkstone.appstore.installer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.darkstone.appstore.data.local.InstalledAppsProvider
import com.darkstone.appstore.notifications.StoreNotifier
import java.io.File

/**
 * "Yükle" bildirim aksiyonundan gelir; indirilmiş ve doğrulanmış APK için
 * PackageInstaller oturumunu başlatır.
 */
class InstallReadyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appId = intent.getStringExtra(EXTRA_APP_ID) ?: return
        val versionCode = intent.getLongExtra(EXTRA_VERSION_CODE, -1L)
        if (versionCode < 0L) return

        NotificationManagerCompat.from(context)
            .cancel(StoreNotifier.downloadReadyId(appId))

        val apkFile = File(File(context.cacheDir, "apks"), "${appId}_${versionCode}.apk")
        if (!apkFile.exists()) {
            StoreNotifier(context).notifyError(
                "Kuruluma hazır APK yok",
                "APK dosyası bulunamadı; uygulamayı yeniden indirin."
            )
            return
        }

        val installManager = InstallManager(context)
        if (!installManager.canInstallApks()) {
            context.startActivity(installManager.unknownSourcesSettingsIntent())
            return
        }

        runCatching {
            val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME)
            val isUpdate = packageName != null &&
                InstalledAppsProvider(context).getInstalledVersionCode(packageName) != null
            installManager.installApk(apkFile, isUpdate = isUpdate)
        }
            .onFailure { error ->
                StoreNotifier(context).notifyError(
                    "Kurulum başlatılamadı",
                    error.message ?: "Bilinmeyen hata"
                )
            }
    }

    companion object {
        const val EXTRA_APP_ID = "app_id"
        const val EXTRA_VERSION_CODE = "version_code"
        const val EXTRA_PACKAGE_NAME = "package_name"
    }
}
