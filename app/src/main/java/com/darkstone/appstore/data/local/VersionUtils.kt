package com.darkstone.appstore.data.local

import com.darkstone.appstore.data.model.LatestRelease

/** "1.0.2.1", "v2.3" gibi adları sayısal parçalara ayırır. */
fun parseVersionName(raw: String?): List<Int>? {
    if (raw.isNullOrBlank()) return null
    val parts = raw.trim()
        .removePrefix("v")
        .split('.', '-', '_', ' ')
        .mapNotNull { segment -> segment.takeWhile(Char::isDigit).toIntOrNull() }
    return parts.ifEmpty { null }
}

fun compareVersionNames(a: List<Int>, b: List<Int>): Int {
    for (index in 0 until maxOf(a.size, b.size)) {
        val left = a.getOrElse(index) { 0 }
        val right = b.getOrElse(index) { 0 }
        if (left != right) return left.compareTo(right)
    }
    return 0
}

/**
 * Katalogdaki sürümün cihazdakinden yeni olup olmadığını belirler.
 *
 * Sürüm adları karşılaştırılabiliyorsa o esas alınır; aynı sürüm adı "güncel"
 * sayılır. Böylece APK'ların farklı versionCode şemaları (ör. 18'e karşı 100201)
 * yanlış "Güncelle" göstergesine yol açmaz. Adlar ayrıştırılamıyorsa
 * versionCode'a düşülür.
 */
fun isReleaseNewer(
    installedVersionName: String?,
    installedVersionCode: Long,
    release: LatestRelease
): Boolean {
    val installed = parseVersionName(installedVersionName)
    val catalog = parseVersionName(release.versionName)
    return when {
        installed != null && catalog != null ->
            compareVersionNames(catalog, installed) > 0
        else -> release.versionCode > installedVersionCode
    }
}
