package com.darkstone.appstore.data.local

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build

class InstalledAppsProvider(private val context: Context) {

    private fun packageInfo(packageName: String): PackageInfo {
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
        }
    }

    /** `longVersionCode` yalnızca API 28+; 26–27 için `versionCode` kullanılır. */
    private fun PackageInfo.versionCodeCompat(): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            longVersionCode
        } else {
            @Suppress("DEPRECATION")
            versionCode.toLong()
        }

    fun getInstalledVersionCode(packageName: String): Long? = runCatching {
        packageInfo(packageName).versionCodeCompat()
    }.getOrNull()

    fun getInstalledVersionName(packageName: String): String? = runCatching {
        packageInfo(packageName).versionName
    }.getOrNull()

    /** Sürüm kodu ve adını tek bir PackageManager sorgusuyla döndürür. */
    fun getInstalledInfo(packageName: String): InstalledPackageInfo? = runCatching {
        val info = packageInfo(packageName)
        InstalledPackageInfo(
            versionCode = info.versionCodeCompat(),
            versionName = info.versionName
        )
    }.getOrNull()

    fun launchIntent(packageName: String): Intent? =
        context.packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

data class InstalledPackageInfo(
    val versionCode: Long,
    val versionName: String?
)
