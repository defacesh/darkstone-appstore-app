package com.darkstone.appstore.data.repository

import com.darkstone.appstore.data.model.CatalogResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/** Katalog yanıtı ve bunun önbellekten mi geldiği bilgisi. */
data class CatalogLoad(
    val catalog: CatalogResponse,
    val fromCache: Boolean
)

class CatalogRepository(
    private val client: OkHttpClient,
    private val cacheDir: File,
    private val catalogUrl: String,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    private val snapshotFile = File(cacheDir, "catalog_snapshot.json")
    private val etagFile = File(cacheDir, "catalog_etag.txt")

    /**
     * [forceRefresh] true ise ETag gönderilmez ve sunucudan tam yanıt istenir.
     * Ağ hatasında son başarılı anlık görüntü dönerken [CatalogLoad.fromCache]
     * true olur; böylece arayüz eski veri gösterdiğini söyleyebilir.
     */
    suspend fun loadCatalog(forceRefresh: Boolean = false): Result<CatalogLoad> =
        withContext(Dispatchers.IO) {
            cacheDir.mkdirs()
            val cachedEtag = if (!forceRefresh && etagFile.exists()) {
                etagFile.readText().trim()
            } else {
                null
            }

            val reqBuilder = Request.Builder().url(catalogUrl)
            if (!cachedEtag.isNullOrEmpty()) {
                reqBuilder.header("If-None-Match", cachedEtag)
            }

            var fromCache = false
            val result = runCatching {
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    when (resp.code) {
                        304 -> readSnapshot() ?: error("304 alındı ama snapshot yok")
                        in 200..299 -> {
                            val body = resp.body?.string() ?: error("Boş katalog yanıtı")
                            val parsed = json.decodeFromString<CatalogResponse>(body)
                            snapshotFile.writeText(body)
                            resp.header("ETag")?.let { etagFile.writeText(it) }
                            parsed
                        }
                        else -> readSnapshot()?.also { fromCache = true }
                            ?: error("HTTP ${resp.code}")
                    }
                }
            }.recoverCatching { err ->
                readSnapshot()?.also { fromCache = true } ?: throw err
            }

            result.map { CatalogLoad(catalog = it, fromCache = fromCache) }
        }

    private fun readSnapshot(): CatalogResponse? {
        if (!snapshotFile.exists()) return null
        return runCatching {
            json.decodeFromString<CatalogResponse>(snapshotFile.readText())
        }.getOrNull()
    }
}
