package com.ahil.apphub.ui.image

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Fetches, downsamples, and caches remote app icons in a bounded memory LRU cache. */
object AppIconLoader {

    private const val MAX_CACHE_KB = 6 * 1024
    private const val MAX_ICON_PX = 192
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000

    private data class CachedIcon(
        val bitmap: ImageBitmap,
        val sizeKb: Int,
    )

    private val memoryCache = object : LruCache<String, CachedIcon>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: CachedIcon): Int = value.sizeKb
    }

    fun getCached(packageName: String): ImageBitmap? = memoryCache.get(packageName)?.bitmap

    suspend fun loadRemoteIcon(
        packageName: String,
        iconUrl: String?,
        repo: String,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        memoryCache.get(packageName)?.let { return@withContext it.bitmap }

        val candidates = buildList {
            iconUrl?.takeIf { it.isNotBlank() }?.let(::add)
            if (repo.isNotBlank()) {
                add("https://raw.githubusercontent.com/$repo/main/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png")
                add("https://raw.githubusercontent.com/$repo/main/app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp")
            }
        }

        for (url in candidates) {
            val cached = fetchAndDecode(url)
            if (cached != null) {
                memoryCache.put(packageName, cached)
                return@withContext cached.bitmap
            }
        }
        null
    }

    private fun fetchAndDecode(url: String): CachedIcon? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Astra/1.4 (Android)")
        }
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            val bytes = connection.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_ICON_PX)
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@runCatching null
            val sizeKb = (bitmap.allocationByteCount / 1024).coerceAtLeast(1)
            CachedIcon(bitmap = bitmap.asImageBitmap(), sizeKb = sizeKb)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun calculateInSampleSize(width: Int, height: Int, maxPx: Int): Int {
        var sampleSize = 1
        while (width / sampleSize > maxPx || height / sampleSize > maxPx) {
            sampleSize *= 2
        }
        return sampleSize
    }
}
