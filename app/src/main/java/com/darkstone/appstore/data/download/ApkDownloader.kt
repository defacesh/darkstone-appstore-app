package com.darkstone.appstore.data.download

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Progress(val bytesRead: Long, val totalBytes: Long?) : DownloadState
    data object Verifying : DownloadState
    data class Completed(val apkFile: File) : DownloadState
    data class Failed(val reason: String) : DownloadState
    data object Cancelled : DownloadState
}

class ApkDownloader(
    private val client: OkHttpClient,
    private val apkCacheDir: File
) {
    fun downloadAndVerify(
        appId: String,
        versionCode: Long,
        url: String,
        expectedSha256: String,
        forceRedownload: Boolean = false
    ): Flow<DownloadState> = flow {
        apkCacheDir.mkdirs()
        val targetFile = File(apkCacheDir, "${appId}_${versionCode}.apk")
        val tempFile = File(apkCacheDir, "${appId}_${versionCode}.part")

        if (forceRedownload) {
            // Sıfırdan indir: önbellekteki ve yarım kalmış dosyaları at.
            targetFile.delete()
            tempFile.delete()
        }

        if (targetFile.exists() && expectedSha256.isNotBlank()) {
            emit(DownloadState.Verifying)
            if (computeSha256(targetFile).equals(expectedSha256.trim(), ignoreCase = true)) {
                emit(DownloadState.Completed(targetFile))
                return@flow
            }
            targetFile.delete()
        }

        emit(DownloadState.Progress(0L, null))

        // GitHub gibi sunucular Range destekliyorsa parçalı indir.
        val rangedSize = probeRangedSize(url)
        var downloadedInParallel = false
        if (rangedSize != null && rangedSize >= PARALLEL_MIN_BYTES) {
            try {
                emitAll(downloadParallel(url, rangedSize, tempFile, appId, versionCode))
                downloadedInParallel = true
            } catch (e: CancellationException) {
                tempFile.delete()
                throw e
            } catch (e: Exception) {
                Log.w("ApkDownloader", "parallel fallback", e)
                // Range desteklenmiyor/başarısız: sıralı indirmeye düş.
                tempFile.delete()
                emit(DownloadState.Progress(0L, null))
            }
        }

        if (!downloadedInParallel) {
            val request = Request.Builder().url(url).build()
            val call = client.newCall(request)

            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        emit(DownloadState.Failed("İndirme hatası: HTTP ${response.code}"))
                        return@flow
                    }
                    val body = response.body ?: run {
                        emit(DownloadState.Failed("Boş APK yanıtı"))
                        return@flow
                    }
                    val totalBytes = body.contentLength().takeIf { it > 0L }
                    var bytesRead = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                            var lastEmitAt = 0L
                            var lastPercent = -1
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                bytesRead += read
                                output.write(buffer, 0, read)

                                // Her parçada UI'ı yeniden çizdirmek yerine
                                // yüzde değişiminde ya da 250 ms'de bir bildir.
                                val now = System.currentTimeMillis()
                                val percent = totalBytes
                                    ?.let { ((bytesRead * 100) / it).toInt() }
                                    ?: -1
                                if (percent != lastPercent || now - lastEmitAt >= PROGRESS_INTERVAL_MS) {
                                    lastPercent = percent
                                    lastEmitAt = now
                                    emit(DownloadState.Progress(bytesRead, totalBytes))
                                }
                            }
                            output.fd.sync()
                        }
                    }
                }

                emit(DownloadState.Verifying)
                val actualSha256 = computeSha256(tempFile)
                if (expectedSha256.isNotBlank() && !actualSha256.equals(expectedSha256.trim(), ignoreCase = true)) {
                    tempFile.delete()
                    targetFile.delete()
                    emit(DownloadState.Failed("SHA-256 uyuşmazlığı; dosya silindi."))
                    return@flow
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                emit(DownloadState.Completed(targetFile))
            } catch (e: CancellationException) {
                tempFile.delete()
                throw e
            } catch (e: Exception) {
                tempFile.delete()
                if (call.isCanceled()) {
                    emit(DownloadState.Cancelled)
                } else {
                    emit(DownloadState.Failed(e.message ?: "İndirme başarısız"))
                }
            }
            return@flow
        }

        emit(DownloadState.Verifying)
        val actualSha256 = computeSha256(tempFile)
        if (expectedSha256.isNotBlank() && !actualSha256.equals(expectedSha256.trim(), ignoreCase = true)) {
            tempFile.delete()
            targetFile.delete()
            emit(DownloadState.Failed("SHA-256 uyuşmazlığı; dosya silindi."))
            return@flow
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        emit(DownloadState.Completed(targetFile))
    }.flowOn(Dispatchers.IO)

    /**
     * Sunucunun Range desteğini ve toplam boyutu 1 baytlık bir istekle yoklar.
     * Desteklenmiyorsa null döner.
     */
    private fun probeRangedSize(url: String): Long? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("Range", "bytes=0-0")
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code != 206) return@use null
            response.header("Content-Range")
                ?.substringAfterLast('/')
                ?.toLongOrNull()
        }
    }.getOrNull()

    /**
     * Dosyayı [PARALLEL_PARTS] parçaya bölüp eşzamanlı indirir, sonra birleştirir.
     * Tek bağlantının tavan yaptığı durumlarda toplam hızı artırır.
     */
    private fun downloadParallel(
        url: String,
        totalBytes: Long,
        targetFile: File,
        appId: String,
        versionCode: Long
    ): Flow<DownloadState> = channelFlow {
        val partCount = PARALLEL_PARTS
        val partSize = (totalBytes + partCount - 1) / partCount
        val partFiles = (0 until partCount).map {
            File(apkCacheDir, "${appId}_${versionCode}.part$it")
        }
        val downloaded = AtomicLong(0L)

        val progressWatcher = launch {
            var lastPercent = -1
            while (isActive) {
                delay(PROGRESS_INTERVAL_MS)
                val bytes = downloaded.get()
                val percent = ((bytes * 100) / totalBytes).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    send(DownloadState.Progress(bytes, totalBytes))
                }
            }
        }

        try {
            coroutineScope {
                partFiles.forEachIndexed { index, partFile ->
                    val start = index * partSize
                    val end = min(start + partSize - 1, totalBytes - 1)
                    launch(Dispatchers.IO) {
                        downloadRange(url, start, end, partFile) { delta ->
                            downloaded.addAndGet(delta)
                        }
                    }
                }
            }

            FileOutputStream(targetFile).use { output ->
                partFiles.forEach { partFile ->
                    partFile.inputStream().use { input -> input.copyTo(output) }
                    partFile.delete()
                }
                output.fd.sync()
            }
            send(DownloadState.Progress(totalBytes, totalBytes))
        } catch (e: Exception) {
            partFiles.forEach { if (it.exists()) it.delete() }
            throw e
        } finally {
            progressWatcher.cancel()
        }
    }

    private fun downloadRange(
        url: String,
        start: Long,
        end: Long,
        targetFile: File,
        onBytes: (Long) -> Unit
    ) {
        val expected = end - start + 1
        val request = Request.Builder()
            .url(url)
            .header("Range", "bytes=$start-$end")
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code != 206) {
                throw IOException("Range isteği desteklenmedi (HTTP ${response.code})")
            }
            val body = response.body ?: throw IOException("Boş APK yanıtı")
            body.byteStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                    var written = 0L
                    while (written < expected) {
                        val toRead = min(buffer.size.toLong(), expected - written).toInt()
                        val read = input.read(buffer, 0, toRead)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        written += read
                        onBytes(read.toLong())
                    }
                    if (written != expected) {
                        throw IOException("Eksik parça: $written/$expected bayt")
                    }
                }
            }
        }
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val DOWNLOAD_BUFFER_SIZE = 128 * 1024
        const val PROGRESS_INTERVAL_MS = 250L
        const val PARALLEL_PARTS = 4
        const val PARALLEL_MIN_BYTES = 2L * 1024 * 1024
    }
}
