package io.github.yada912.yeahear.engine.lyrics

import android.util.LruCache
import io.github.yada912.yeahear.core.lyrics.LrcParser
import io.github.yada912.yeahear.core.lyrics.LyricsDocument
import io.github.yada912.yeahear.core.playback.Track
import io.github.yada912.yeahear.core.youtube.YtMusicAccount
import io.github.yada912.yeahear.engine.youtube.YtMusicClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Dual-source synced lyrics resolver with bounded 32-track LRU memory cache:
 * 1. LRCLIB (`/api/get` exact duration match, then `/api/search` fuzzy query) — open LRC format.
 * 2. YouTube Music `browse(MPLYt...)` fallback (timed or plain lyrics).
 */
class LyricsClient {
    private val cache = LruCache<String, LyricsDocument>(32)

    suspend fun resolveLyrics(
        track: Track,
        ytLyricsBrowseId: String?,
        account: YtMusicAccount?,
        ytClient: YtMusicClient,
    ): LyricsDocument? {
        cache.get(track.id)?.let { return it }

        val cleanTitle = LrcParser.cleanTrackTitle(track.title)
        val cleanArtist = track.artist
            .substringBefore(" · ")
            .substringBefore(" • ")
            .trim()
        val durationSec = (track.durationMs / 1000L).takeIf { it > 0L }

        val lrcDoc = withContext(Dispatchers.IO) {
            fetchLrclibExact(cleanTitle, cleanArtist, durationSec, track.id)
                ?: fetchLrclibSearch(cleanTitle, cleanArtist, durationSec, track.id)
        }
        if (lrcDoc != null && lrcDoc.isSynced) {
            cache.put(track.id, lrcDoc)
            return lrcDoc
        }

        val ytDoc = if (!ytLyricsBrowseId.isNullOrBlank()) {
            ytClient.fetchYtLyrics(ytLyricsBrowseId, track.id, account).getOrNull()
        } else {
            null
        }

        val best = when {
            ytDoc != null && ytDoc.isSynced -> ytDoc
            lrcDoc != null -> lrcDoc
            ytDoc != null -> ytDoc
            else -> null
        }
        if (best != null) cache.put(track.id, best)
        return best
    }

    fun clear() {
        cache.evictAll()
    }

    private fun fetchLrclibExact(
        title: String,
        artist: String,
        durationSec: Long?,
        trackId: String,
    ): LyricsDocument? {
        if (title.isBlank() || artist.isBlank()) return null
        val params = buildString {
            append("track_name=").append(encode(title))
            append("&artist_name=").append(encode(artist))
            if (durationSec != null) append("&duration=").append(durationSec)
        }
        val raw = get("https://lrclib.net/api/get?$params") ?: return null
        return LrcParser.parseLrclibResponse(raw, trackId, durationSec)
    }

    private fun fetchLrclibSearch(
        title: String,
        artist: String,
        durationSec: Long?,
        trackId: String,
    ): LyricsDocument? {
        val query = "$title $artist".trim()
        if (query.isBlank()) return null
        val raw = get("https://lrclib.net/api/search?q=${encode(query)}") ?: return null
        return LrcParser.parseLrclibResponse(raw, trackId, durationSec)
    }

    private fun get(urlString: String): String? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun encode(v: String): String = URLEncoder.encode(v, Charsets.UTF_8.name())

    companion object {
        private const val USER_AGENT = "yea-hear/0.1 (https://github.com/Yada912/yea-hear)"
        private const val TIMEOUT_MS = 6_000
    }
}
