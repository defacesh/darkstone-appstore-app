package com.darkstone.appstore.data.local

import com.darkstone.appstore.data.model.AppItem
import com.darkstone.appstore.data.model.CatalogResponse

class SelfUpdateChecker(private val installedAppsProvider: InstalledAppsProvider) {

    fun findStoreUpdate(catalog: CatalogResponse): AppItem? {
        val selfMeta = catalog.storeSelfUpdate ?: return null
        val entry = catalog.apps.firstOrNull {
            it.id == selfMeta.id || it.packageName == selfMeta.packageName
        } ?: return null

        val currentCode = installedAppsProvider.getInstalledVersionCode(selfMeta.packageName) ?: return null
        val currentName = installedAppsProvider.getInstalledVersionName(selfMeta.packageName)
        return if (isReleaseNewer(currentName, currentCode, entry.latestRelease)) entry else null
    }
}
