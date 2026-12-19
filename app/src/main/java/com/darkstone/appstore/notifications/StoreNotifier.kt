package com.darkstone.appstore.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.darkstone.appstore.MainActivity
import com.darkstone.appstore.R
import com.darkstone.appstore.data.local.AppSettingsStore
import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.installer.InstallReadyReceiver
import kotlin.math.absoluteValue

/**
 * Gürültüsüz, aksiyon odaklı bildirimler:
 * - `updates`: yeni sürüm özeti + mağaza güncellemesi
 * - `downloads`: APK doğrulandı, kuruluma hazır
 * - `alerts`: indirme/kurulum hataları
 * Yüzde ilerlemesi veya değişikliksiz senkron bildirimi gönderilmez.
 */
class StoreNotifier(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)
    private val prefs =
        context.getSharedPreferences("darkstone_notifications", Context.MODE_PRIVATE)
    private val settingsStore = AppSettingsStore(context)

    fun ensureChannels() {
        val systemManager = context.getSystemService(NotificationManager::class.java)
        systemManager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_UPDATES,
                    "Güncellemeler",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Yeni uygulama ve mağaza sürümleri"
                },
                NotificationChannel(
                    CHANNEL_DOWNLOADS,
                    "İndirme durumu",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "APK indirme ve doğrulama sonuçları"
                },
                NotificationChannel(
                    CHANNEL_ALERTS,
                    "Hatalar ve uyarılar",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "İndirme ve kurulum sorunları"
                }
            )
        )
    }

    private enum class Category { UPDATES, DOWNLOADS, ALERTS }

    private fun canPost(category: Category): Boolean {
        val settings = settingsStore.load()
        if (!settings.notificationsEnabled) return false
        val categoryEnabled = when (category) {
            Category.UPDATES -> settings.updateNotifications
            Category.DOWNLOADS -> settings.downloadNotifications
            Category.ALERTS -> settings.alertNotifications
        }
        if (!categoryEnabled) return false
        if (!manager.areNotificationsEnabled()) return false
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return true
    }

    /** Birden fazla uygulama için tek özet bildirim; aynı imza tekrar gönderilmez. */
    fun notifyUpdatesAvailable(apps: List<AppItem>) {
        if (apps.isEmpty()) {
            manager.cancel(NOTIF_UPDATES)
            prefs.edit().remove(KEY_UPDATES).apply()
            return
        }
        if (!canPost(Category.UPDATES)) return

        val signature = apps
            .map { "${it.id}:${it.latestRelease.versionCode}" }
            .sorted()
            .joinToString(",")
        if (prefs.getString(KEY_UPDATES, null) == signature) return

        val names = apps.take(3).joinToString(", ") { it.name }
        val extra = if (apps.size > 3) " ve ${apps.size - 3} uygulama daha" else ""
        val title = if (apps.size == 1) {
            "${apps.first().name} güncellenebilir"
        } else {
            "${apps.size} uygulama güncellenebilir"
        }
        val notification = base(CHANNEL_UPDATES)
            .setContentTitle(title)
            .setContentText("$names$extra")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$names$extra için yeni sürüm mevcut.")
            )
            .setContentIntent(mainPendingIntent(REQ_UPDATES))
            .setAutoCancel(true)
            .build()

        post(NOTIF_UPDATES, notification)
        prefs.edit().putString(KEY_UPDATES, signature).apply()
    }

    fun notifyStoreUpdate(app: AppItem) {
        if (!canPost(Category.UPDATES)) return
        val signature = "${app.latestRelease.versionCode}"
        if (prefs.getString(KEY_STORE, null) == signature) return

        val notification = base(CHANNEL_UPDATES)
            .setContentTitle("Mağaza güncellemesi hazır")
            .setContentText("Darkstone App Store v${app.latestRelease.versionName}")
            .setContentIntent(mainPendingIntent(REQ_STORE))
            .setAutoCancel(true)
            .build()

        post(NOTIF_STORE, notification)
        prefs.edit().putString(KEY_STORE, signature).apply()
    }

    /** SHA-256 doğrulaması geçen APK için kurulum aksiyonlu bildirim. */
    fun notifyDownloadReady(app: AppItem) {
        if (!canPost(Category.DOWNLOADS)) return
        val id = downloadReadyId(app.id)
        val installIntent = Intent(context, InstallReadyReceiver::class.java).apply {
            putExtra(InstallReadyReceiver.EXTRA_APP_ID, app.id)
            putExtra(InstallReadyReceiver.EXTRA_VERSION_CODE, app.latestRelease.versionCode)
            putExtra(InstallReadyReceiver.EXTRA_PACKAGE_NAME, app.packageName)
        }
        val installPending = PendingIntent.getBroadcast(
            context,
            id,
            installIntent,
            pendingFlags()
        )

        val notification = base(CHANNEL_DOWNLOADS)
            .setContentTitle("${app.name} yüklemeye hazır")
            .setContentText("SHA-256 doğrulaması geçti. Kurmak için dokun.")
            .setContentIntent(mainPendingIntent(id))
            .addAction(0, "Yükle", installPending)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()

        post(id, notification)
    }

    fun cancelDownloadReady(appId: String) {
        manager.cancel(downloadReadyId(appId))
    }

    /** Güncelleme kanalındaki bekleyen bildirimleri kaldırır. */
    fun cancelUpdateNotifications() {
        manager.cancel(NOTIF_UPDATES)
        manager.cancel(NOTIF_STORE)
    }

    /** Tüm mağaza bildirimlerini kaldırır. */
    fun cancelAll() {
        manager.cancelAll()
    }

    fun notifyError(title: String, message: String) {
        if (!canPost(Category.ALERTS)) return
        val notification = base(CHANNEL_ALERTS)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(mainPendingIntent(REQ_ERROR))
            .setAutoCancel(true)
            .build()

        post(NOTIF_ERROR, notification)
    }

    /** Çağrılmadan önce [canPost] ile izin kontrol edilir. */
    @SuppressLint("MissingPermission")
    private fun post(id: Int, notification: Notification) {
        runCatching { manager.notify(id, notification) }
    }

    private fun base(channel: String): NotificationCompat.Builder =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF7C5CFF.toInt())
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

    private fun mainPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(context, requestCode, intent, pendingFlags())
    }

    private fun pendingFlags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    companion object {
        const val CHANNEL_UPDATES = "updates"
        const val CHANNEL_DOWNLOADS = "downloads"
        const val CHANNEL_ALERTS = "alerts"

        private const val NOTIF_UPDATES = 1001
        private const val NOTIF_STORE = 1002
        private const val NOTIF_ERROR = 3001

        private const val REQ_UPDATES = 10
        private const val REQ_STORE = 11
        private const val REQ_ERROR = 12

        private const val KEY_UPDATES = "last_updates_signature"
        private const val KEY_STORE = "last_store_signature"

        fun downloadReadyId(appId: String): Int =
            2000 + (appId.hashCode().absoluteValue % 1000)
    }
}
