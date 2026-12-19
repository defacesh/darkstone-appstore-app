package com.darkstone.appstore.data.local

import android.content.Context

data class AppSettings(
    val wifiOnlyDownloads: Boolean = false,
    val showUpdateBadge: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val updateNotifications: Boolean = true,
    val downloadNotifications: Boolean = true,
    val alertNotifications: Boolean = true,
    val onboardingCompleted: Boolean = false
)

class AppSettingsStore(context: Context) {

    private val prefs =
        context.getSharedPreferences("darkstone_store", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        wifiOnlyDownloads = prefs.getBoolean(KEY_WIFI_ONLY, false),
        showUpdateBadge = prefs.getBoolean(KEY_UPDATE_BADGE, true),
        notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS, true),
        updateNotifications = prefs.getBoolean(KEY_NOTIF_UPDATES, true),
        downloadNotifications = prefs.getBoolean(KEY_NOTIF_DOWNLOADS, true),
        alertNotifications = prefs.getBoolean(KEY_NOTIF_ALERTS, true),
        onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING, false)
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_WIFI_ONLY, settings.wifiOnlyDownloads)
            .putBoolean(KEY_UPDATE_BADGE, settings.showUpdateBadge)
            .putBoolean(KEY_NOTIFICATIONS, settings.notificationsEnabled)
            .putBoolean(KEY_NOTIF_UPDATES, settings.updateNotifications)
            .putBoolean(KEY_NOTIF_DOWNLOADS, settings.downloadNotifications)
            .putBoolean(KEY_NOTIF_ALERTS, settings.alertNotifications)
            .putBoolean(KEY_ONBOARDING, settings.onboardingCompleted)
            .apply()
    }

    private companion object {
        const val KEY_WIFI_ONLY = "wifi_only_downloads"
        const val KEY_UPDATE_BADGE = "show_update_badge"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_NOTIF_UPDATES = "notifications_updates"
        const val KEY_NOTIF_DOWNLOADS = "notifications_downloads"
        const val KEY_NOTIF_ALERTS = "notifications_alerts"
        const val KEY_ONBOARDING = "onboarding_completed"
    }
}
