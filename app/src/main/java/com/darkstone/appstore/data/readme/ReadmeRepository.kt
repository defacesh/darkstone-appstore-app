package com.darkstone.appstore.data.readme

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

data class ReadmeDocument(
    val repo: String,
    val branch: String,
    val markdown: String,
    /** Göreli bağlantı/görsel yollarını çözmek için taban adres. */
    val baseUrl: String
)

/**
 * README getirici.
 *
 * - [readmeUrl] verilmişse doğrudan o adres yüklenir.
 * - Verilmemişse `main`, ardından `master` dalında Türkçe README adları
 *   (`README.tr.md`, `README_TR.md`, `README-tr.md`) ve son olarak
 *   `README.md` denenir.
 * - İlk başarılı yanıt bellek + disk önbelleğine yazılır; ağ hatasında
 *   disk önbelleği kullanılır.
 */
class ReadmeRepository(
    private val client: OkHttpClient,
    private val cacheDir: File
) {
    private val memoryCache = mutableMapOf<String, ReadmeDocument>()
    private val lock = Any()

    suspend fun loadReadme(
        repo: String,
        readmeUrl: String? = null,
        forceRefresh: Boolean = false
    ): Result<ReadmeDocument> = withContext(Dispatchers.IO) {
        val directUrl = readmeUrl?.takeIf { it.isNotBlank() }
        if (repo.isBlank() && directUrl == null) {
            return@withContext Result.failure(
                IllegalArgumentException("Repo veya README adresi yok")
            )
        }
        val cacheKey = directUrl ?: repo

        if (!forceRefresh) {
            synchronized(lock) { memoryCache[cacheKey] }?.let {
                return@withContext Result.success(it)
            }
            readFromDisk(cacheKey = cacheKey, repo = repo)?.let { cached ->
                synchronized(lock) { memoryCache[cacheKey] = cached }
                return@withContext Result.success(cached)
            }
        }

        val fetched = fetch(repo = repo, directUrl = directUrl)
        fetched.onSuccess { document ->
            synchronized(lock) { memoryCache[cacheKey] = document }
            writeToDisk(cacheKey = cacheKey, document = document)
        }
        fetched
    }

    fun clearCache() {
        synchronized(lock) { memoryCache.clear() }
        cacheDir.deleteRecursively()
    }

    private fun fetch(repo: String, directUrl: String?): Result<ReadmeDocument> {
        if (directUrl != null) {
            return fetchUrl(repo = repo, url = directUrl)
        }

        var lastError: Throwable? = null
        for (branch in BRANCHES) {
            for (fileName in README_NAMES) {
                val url = "https://raw.githubusercontent.com/$repo/$branch/$fileName"
                val result = fetchUrl(repo = repo, url = url)
                if (result.isSuccess) return result
                lastError = result.exceptionOrNull()
            }
        }
        return Result.failure(lastError ?: IOException("README bulunamadı"))
    }

    private fun fetchUrl(repo: String, url: String): Result<ReadmeDocument> {
        return try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (response.code != 200) {
                    return Result.failure(IOException("HTTP ${response.code}"))
                }
                val body = response.body?.string()
                if (body.isNullOrBlank()) {
                    return Result.failure(IOException("Boş README"))
                }
                val branch = BRANCH_REGEX.find(url)?.groupValues?.get(1) ?: "main"
                Result.success(
                    ReadmeDocument(
                        repo = repo,
                        branch = branch,
                        markdown = body,
                        baseUrl = url.substringBeforeLast('/') + "/"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun cacheFile(cacheKey: String): File {
        val safeName = cacheKey.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(cacheDir, "$safeName.md")
    }

    private fun writeToDisk(cacheKey: String, document: ReadmeDocument) {
        runCatching {
            cacheDir.mkdirs()
            cacheFile(cacheKey).writeText(
                MAGIC + "\n" +
                    document.branch + "\n" +
                    document.baseUrl + "\n" +
                    document.markdown
            )
        }
    }

    private fun readFromDisk(cacheKey: String, repo: String): ReadmeDocument? = runCatching {
        val file = cacheFile(cacheKey)
        if (!file.exists()) return@runCatching null
        val text = file.readText()

        if (text.startsWith(MAGIC + "\n")) {
            val rest = text.removePrefix(MAGIC + "\n")
            val branch = rest.substringBefore('\n')
            val afterBranch = rest.substringAfter('\n', "")
            val baseUrl = afterBranch.substringBefore('\n')
            val markdown = afterBranch.substringAfter('\n', "")
            if (markdown.isBlank()) return@runCatching null
            ReadmeDocument(
                repo = repo,
                branch = branch,
                markdown = markdown,
                baseUrl = baseUrl
            )
        } else {
            // Eski önbellek biçimi: branch + Markdown.
            val branch = text.substringBefore('\n')
            val markdown = text.substringAfter('\n', "")
            if (markdown.isBlank()) return@runCatching null
            ReadmeDocument(
                repo = repo,
                branch = branch,
                markdown = markdown,
                baseUrl = "https://raw.githubusercontent.com/$repo/$branch/"
            )
        }
    }.getOrNull()

    private companion object {
        const val MAGIC = "DARKSTONE_README_V2"
        val BRANCHES = listOf("main", "master")
        val README_NAMES = listOf(
            "README.tr.md",
            "README_TR.md",
            "README-tr.md",
            "README.md"
        )
        val BRANCH_REGEX = Regex("/(main|master)/")
    }
}
