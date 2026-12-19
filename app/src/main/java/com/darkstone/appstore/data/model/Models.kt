package com.darkstone.appstore.data.model

import kotlinx.serialization.Serializable

@Serializable
data class CatalogResponse(
    val schemaVersion: Int = 1,
    val updatedAt: String = "",
    val storeSelfUpdate: StoreSelfUpdate? = null,
    val apps: List<AppItem> = emptyList()
)

@Serializable
data class StoreSelfUpdate(
    val id: String,
    val packageName: String
)

@Serializable
data class AppItem(
    val id: String,
    val name: String,
    val packageName: String,
    val repo: String,
    val platform: String = "android",
    val category: String,
    val summary: String,
    val iconUrl: String? = null,
    val featureGraphicUrl: String? = null,
    val readmeUrl: String? = null,
    val screenshots: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val latestRelease: LatestRelease = LatestRelease()
)

@Serializable
data class LatestRelease(
    val versionCode: Long = 0L,
    val versionName: String = "",
    val apkUrl: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0L,
    val changelog: String = ""
) {
    /** APK gerçekten indirilebilir bir yayın var mı? */
    val isAvailable: Boolean
        get() = apkUrl.isNotBlank() && versionCode > 0L
}

sealed interface InstallState {
    data object NotInstalled : InstallState
    data object UpdateAvailable : InstallState
    data object Installed : InstallState
    data class Downloading(val progressPercent: Int) : InstallState
    data object Verifying : InstallState
    data class ReadyToInstall(val isUpdate: Boolean = false) : InstallState
    data object WaitingForWifi : InstallState
}
