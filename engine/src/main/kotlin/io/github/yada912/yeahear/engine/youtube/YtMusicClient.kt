package io.github.yada912.yeahear.engine.youtube

import io.github.yada912.yeahear.core.lyrics.LyricsDocument
import io.github.yada912.yeahear.core.youtube.AccountProfile
import io.github.yada912.yeahear.core.youtube.LikeStatus
import io.github.yada912.yeahear.core.youtube.YtBrowsePage
import io.github.yada912.yeahear.core.youtube.YtMusicAccount
import io.github.yada912.yeahear.core.youtube.YtMusicAuth
import io.github.yada912.yeahear.core.youtube.YtMusicBrowse
import io.github.yada912.yeahear.core.youtube.YtWatchNext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight YouTube Music `WEB_REMIX` InnerTube client over stdlib [HttpURLConnection].
 * Attaches `SAPISIDHASH` authorization when a signed-in [YtMusicAccount] is provided.
 * Zero cookies or headers are ever logged.
 */
class YtMusicClient {
    suspend fun fetchAccountProfile(account: YtMusicAccount): Result<AccountProfile?> = withContext(Dispatchers.IO) {
        runCatching {
            val body = YtMusicBrowse.buildAccountMenuBody(account.visitorData)
            val raw = post("account/account_menu", body, account)
            YtMusicAuth.parseAccountMenu(raw)
        }
    }

    suspend fun browse(
        browseId: String,
        params: String? = null,
        continuation: String? = null,
        account: YtMusicAccount? = null,
    ): Result<YtBrowsePage> = withContext(Dispatchers.IO) {
        runCatching {
            val body = YtMusicBrowse.buildBrowseBody(
                browseId = browseId,
                params = params,
                continuation = continuation,
                visitorData = account?.visitorData.orEmpty(),
            )
            val raw = post("browse", body, account)
            YtMusicBrowse.parseBrowsePage(raw)
        }
    }

    suspend fun watchNext(
        videoId: String,
        playlistId: String? = null,
        params: String? = null,
        account: YtMusicAccount? = null,
    ): Result<YtWatchNext> = withContext(Dispatchers.IO) {
        runCatching {
            val body = YtMusicBrowse.buildNextBody(
                videoId = videoId,
                playlistId = playlistId,
                params = params,
                visitorData = account?.visitorData.orEmpty(),
            )
            val raw = post("next", body, account)
            YtMusicBrowse.parseWatchNext(raw)
        }
    }

    suspend fun fetchYtLyrics(
        browseId: String,
        trackId: String,
        account: YtMusicAccount? = null,
    ): Result<LyricsDocument?> = withContext(Dispatchers.IO) {
        runCatching {
            val body = YtMusicBrowse.buildBrowseBody(
                browseId = browseId,
                visitorData = account?.visitorData.orEmpty(),
            )
            val raw = post("browse", body, account)
            YtMusicBrowse.parseYtMusicLyrics(raw, trackId)
        }
    }

    suspend fun setLikeStatus(
        videoId: String,
        status: LikeStatus,
        account: YtMusicAccount,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = when (status) {
                LikeStatus.LIKE -> "like/like"
                LikeStatus.DISLIKE -> "like/dislike"
                LikeStatus.INDIFFERENT -> "like/removelike"
            }
            val body = YtMusicBrowse.buildLikeBody(videoId, account.visitorData)
            post(endpoint, body, account)
            Unit
        }
    }

    suspend fun createPlaylist(
        title: String,
        videoIds: List<String>,
        account: YtMusicAccount,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val body = YtMusicBrowse.buildCreatePlaylistBody(title, videoIds, visitorData = account.visitorData)
            val raw = post("playlist/create", body, account)
            val match = Regex("\"playlistId\"\\s*:\\s*\"([^\"]+)\"").find(raw)
            match?.groupValues?.getOrNull(1).orEmpty()
        }
    }

    suspend fun addToPlaylist(
        playlistId: String,
        videoIds: List<String>,
        account: YtMusicAccount,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = YtMusicBrowse.buildEditPlaylistAddBody(playlistId, videoIds, account.visitorData)
            post("browse/edit_playlist", body, account)
            Unit
        }
    }

    suspend fun setSubscribed(
        channelId: String,
        subscribe: Boolean,
        account: YtMusicAccount,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = if (subscribe) "subscription/subscribe" else "subscription/unsubscribe"
            val body = YtMusicBrowse.buildSubscribeBody(channelId, account.visitorData)
            post(endpoint, body, account)
            Unit
        }
    }

    private fun post(endpoint: String, body: String, account: YtMusicAccount?): String {
        val url = URL("${YtMusicBrowse.MUSIC_API_BASE}$endpoint?prettyPrint=false")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("User-Agent", YtMusicBrowse.WEB_REMIX_USER_AGENT)
            setRequestProperty("Origin", YtMusicBrowse.MUSIC_ORIGIN)
            setRequestProperty("X-Origin", YtMusicBrowse.MUSIC_ORIGIN)
            setRequestProperty("Referer", "${YtMusicBrowse.MUSIC_ORIGIN}/")
            setRequestProperty("X-YouTube-Client-Name", YtMusicBrowse.WEB_REMIX_CLIENT_ID)
            setRequestProperty("X-YouTube-Client-Version", YtMusicBrowse.WEB_REMIX_VERSION)

            if (account != null) {
                val sapisid = YtMusicAuth.extractSapisid(account.cookie)
                if (sapisid != null) {
                    setRequestProperty("Cookie", account.cookie)
                    setRequestProperty("Authorization", YtMusicAuth.buildSapisidHash(sapisid))
                    setRequestProperty("X-Goog-AuthUser", account.authUser.ifBlank { "0" })
                }
                if (account.visitorData.isNotBlank()) {
                    setRequestProperty("X-Goog-Visitor-Id", account.visitorData)
                }
            }
        }
        return try {
            conn.outputStream.use { it.write(body.encodeToByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("YT Music HTTP $code on $endpoint")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 12_000
    }
}
