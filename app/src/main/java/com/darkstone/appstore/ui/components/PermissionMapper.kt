package com.darkstone.appstore.ui.components

enum class PermissionKind {
    LOCATION,
    CAMERA,
    MICROPHONE,
    STORAGE,
    NOTIFICATIONS,
    PACKAGE_INSTALL,
    INTERNET,
    BACKGROUND,
    OTHER
}

data class PermissionInfo(
    val kind: PermissionKind,
    val label: String,
    val description: String,
    val critical: Boolean,
    val permissions: List<String>
)

/**
 * `android.permission.*` adlarını sade Türkçe etiketlere eşler.
 * Bilinmeyen/sistem içi teknik izinler özet çiplerinde gösterilmez.
 */
object PermissionMapper {

    fun classify(permission: String): PermissionInfo? = when (permission) {
        "android.permission.POST_NOTIFICATIONS" -> info(
            permission,
            PermissionKind.NOTIFICATIONS,
            "Bildirim",
            "Güncelleme ve indirme bildirimleri gönderebilir.",
            critical = true
        )

        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION" -> info(
            permission,
            PermissionKind.LOCATION,
            "Konum",
            "Yakındaki içerik ve konum tabanlı özellikler için konumunuza erişebilir.",
            critical = true
        )

        "android.permission.CAMERA" -> info(
            permission,
            PermissionKind.CAMERA,
            "Kamera",
            "Fotoğraf çekmek veya taramak için kamerayı kullanabilir.",
            critical = true
        )

        "android.permission.RECORD_AUDIO" -> info(
            permission,
            PermissionKind.MICROPHONE,
            "Mikrofon",
            "Ses kaydetmek için mikrofonu kullanabilir.",
            critical = true
        )

        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.MANAGE_EXTERNAL_STORAGE" -> info(
            permission,
            PermissionKind.STORAGE,
            "Depolama",
            "Dosyalarınıza erişebilir veya cihazda dosya oluşturabilir.",
            critical = true
        )

        "android.permission.REQUEST_INSTALL_PACKAGES" -> info(
            permission,
            PermissionKind.PACKAGE_INSTALL,
            "Paket kurulumu",
            "Uygulama paketlerini kurabilir veya güncelleyebilir.",
            critical = true
        )

        "android.permission.INTERNET",
        "android.permission.ACCESS_NETWORK_STATE" -> info(
            permission,
            PermissionKind.INTERNET,
            "İnternet",
            "Ağ bağlantısı üzerinden veri alıp gönderebilir.",
            critical = false
        )

        "android.permission.FOREGROUND_SERVICE",
        "android.permission.WAKE_LOCK" -> info(
            permission,
            PermissionKind.BACKGROUND,
            "Arka plan",
            "İşlem sürerken arka planda çalışabilir veya cihazı uyanık tutabilir.",
            critical = false
        )

        else -> null
    }

    /** Aynı türden izinleri (ör. fine/coarse konum) tek çipte birleştirir. */
    fun summarize(permissions: List<String>): List<PermissionInfo> =
        permissions
            .mapNotNull { classify(it) }
            .groupBy { it.kind }
            .map { (_, items) ->
                val first = items.first()
                first.copy(
                    permissions = items.flatMap { it.permissions }.distinct()
                )
            }
            .sortedWith(
                compareByDescending<PermissionInfo> { it.critical }
                    .thenBy { rank(it.kind) }
            )

    /** Özette gösterilmeyen ham izinler (monospace listede gösterilir). */
    fun unknown(permissions: List<String>): List<String> =
        permissions.filter { classify(it) == null }.distinct()

    private fun rank(kind: PermissionKind): Int = when (kind) {
        PermissionKind.LOCATION -> 0
        PermissionKind.CAMERA -> 1
        PermissionKind.MICROPHONE -> 2
        PermissionKind.STORAGE -> 3
        PermissionKind.NOTIFICATIONS -> 4
        PermissionKind.PACKAGE_INSTALL -> 5
        PermissionKind.INTERNET -> 6
        PermissionKind.BACKGROUND -> 7
        PermissionKind.OTHER -> 8
    }

    private fun info(
        permission: String,
        kind: PermissionKind,
        label: String,
        description: String,
        critical: Boolean
    ): PermissionInfo = PermissionInfo(
        kind = kind,
        label = label,
        description = description,
        critical = critical,
        permissions = listOf(permission)
    )
}
