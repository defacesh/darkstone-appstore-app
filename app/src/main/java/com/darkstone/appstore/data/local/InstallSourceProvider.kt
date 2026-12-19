package com.darkstone.appstore.data.local

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

enum class InstallSource {
    DARKSTONE_STORE,
    EXTERNAL_SOURCE,
    NOT_INSTALLED
}

/**
 * Kurulu bir paketin hangi kaynaktan yüklendiğini belirler.
 * API 30+ için [PackageManager.getInstallSourceInfo], alt sürümlerde
 * (deprecated) [PackageManager.getInstallerPackageName] kullanılır.
 */
fun getInstallSource(context: Context, packageName: String): InstallSource {
    val pm = context.packageManager
    return try {
        val fromStore = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val info = pm.getInstallSourceInfo(packageName)
            // Bazı üreticiler (ör. MIUI) kaynağı installingPackageName yerine
            // initiating/originating alanlarına yazabiliyor; hepsini kontrol et.
            listOfNotNull(
                info.installingPackageName,
                info.initiatingPackageName,
                info.originatingPackageName
            ).any { it == context.packageName }
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(packageName) == context.packageName
        }

        if (fromStore) {
            InstallSource.DARKSTONE_STORE
        } else {
            InstallSource.EXTERNAL_SOURCE
        }
    } catch (_: PackageManager.NameNotFoundException) {
        InstallSource.NOT_INSTALLED
    }
}
