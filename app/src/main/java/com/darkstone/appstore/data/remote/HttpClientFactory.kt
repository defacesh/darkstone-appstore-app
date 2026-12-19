package com.darkstone.appstore.data.remote

import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

object HttpClientFactory {
    fun create(cacheDir: File): OkHttpClient {
        val httpCacheDir = File(cacheDir, "http_cache").apply { mkdirs() }
        return OkHttpClient.Builder()
            .cache(Cache(httpCacheDir, 20L * 1024L * 1024L))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
