package com.darkstone.appstore.data.local

import android.content.Context

/**
 * Yoksayılan güncellemeleri kalıcı olarak saklar.
 * Anahtar `uygulamaId:sürümKodu` biçimindedir; yeni bir sürüm çıkınca
 * güncelleme yeniden görünür.
 */
class IgnoredUpdatesStore(context: Context) {

    private val prefs =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Set<String> =
        prefs.getStringSet(KEY_IGNORED, emptySet())?.toSet() ?: emptySet()

    fun save(keys: Set<String>) {
        prefs.edit().putStringSet(KEY_IGNORED, keys).apply()
    }

    companion object {
        private const val PREFS_NAME = "darkstone_store"
        private const val KEY_IGNORED = "ignored_updates"

        fun keyFor(appId: String, versionCode: Long): String = "$appId:$versionCode"
    }
}
