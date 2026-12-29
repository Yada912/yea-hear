package io.github.yada912.yeahear.engine.artwork

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal bounded memory cache for album artwork thumbnails using stdlib [HttpURLConnection]
 * and downsampled [BitmapFactory] decoding (no Glide/Coil dependency overhead).
 */
class ArtworkLoader(maxBytes: Int = DEFAULT_CACHE_BYTES) {
    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    suspend fun load(url: String?, maxDimPx: Int = 512): Bitmap? {
        val clean = url?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") } ?: return null
        cache.get(clean)?.let { return it }

        return withContext(Dispatchers.IO) {
            cache.get(clean)?.let { return@withContext it }
            val bytes = downloadBytes(clean) ?: return@withContext null
            val bitmap = decodeDownsampled(bytes, maxDimPx) ?: return@withContext null
            cache.put(clean, bitmap)
            bitmap
        }
    }

    fun clear() {
        cache.evictAll()
    }

    private fun downloadBytes(url: String): ByteArray? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun decodeDownsampled(bytes: ByteArray, maxDimPx: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val outW = bounds.outWidth
        val outH = bounds.outHeight
        if (outW <= 0 || outH <= 0) return@runCatching null

        var sample = 1
        while (outW / sample > maxDimPx * 2 || outH / sample > maxDimPx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }.getOrNull()

    companion object {
        const val DEFAULT_CACHE_BYTES = 6 * 1024 * 1024
        private const val TIMEOUT_MS = 6_000
    }
}
