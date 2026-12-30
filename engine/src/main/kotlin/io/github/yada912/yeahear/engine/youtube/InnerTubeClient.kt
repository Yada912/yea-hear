package io.github.yada912.yeahear.engine.youtube

import io.github.yada912.yeahear.core.youtube.InnerTubeClientProfile
import io.github.yada912.yeahear.core.youtube.InnerTubeModels
import io.github.yada912.yeahear.core.youtube.ResolvedAudioStream
import io.github.yada912.yeahear.core.youtube.SearchResultItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Direct InnerTube client built on stdlib [HttpURLConnection] (zero OkHttp/Ktor/NewPipeExtractor bloat).
 * Resolves audio-only adaptive formats so video payloads are never downloaded.
 */
class InnerTubeClient {
    suspend fun search(query: String): Result<List<SearchResultItem>> = withContext(Dispatchers.IO) {
        runCatching {
            require(query.isNotBlank()) { "Enter a search query or YouTube URL" }
            val body = InnerTubeModels.buildSearchBody(query, InnerTubeClientProfile.WEB)
            val response = postJson(InnerTubeModels.SEARCH_ENDPOINT, body, InnerTubeClientProfile.WEB)
            InnerTubeModels.parseSearchResponse(response)
        }
    }

    suspend fun resolveAudioStream(
        videoId: String,
        preferredCodec: String = "opus",
        cookie: String? = null,
    ): Result<ResolvedAudioStream> = withContext(Dispatchers.IO) {
        val cleanId = InnerTubeModels.extractVideoId(videoId)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid YouTube video ID"))

        val profiles = listOf(
            InnerTubeClientProfile.ANDROID_VR,
            InnerTubeClientProfile.IOS,
            InnerTubeClientProfile.ANDROID_MUSIC,
        )
        var lastError: Throwable? = null

        for (profile in profiles) {
            val attempt = runCatching {
                val body = InnerTubeModels.buildPlayerBody(cleanId, profile)
                val sendCookie = if (profile == InnerTubeClientProfile.ANDROID_MUSIC) cookie else null
                val response = postJson(InnerTubeModels.PLAYER_ENDPOINT, body, profile, sendCookie)
                InnerTubeModels.parsePlayerAudioStream(response, preferredCodec, profile)
                    ?: run {
                        val reason = InnerTubeModels.parsePlayabilityError(response)
                        val detail = if (reason != null) " ($reason)" else ""
                        throw IOException("No playable audio stream from ${profile.clientName}$detail")
                    }
            }
            if (attempt.isSuccess) return@withContext attempt
            lastError = attempt.exceptionOrNull()
        }
        Result.failure(lastError ?: IOException("Unable to resolve YouTube audio stream"))
    }

    private fun postJson(
        endpoint: String,
        body: String,
        profile: InnerTubeClientProfile,
        cookie: String? = null,
    ): String {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("User-Agent", profile.userAgent)
            setRequestProperty("X-YouTube-Client-Name", profile.clientNameHeaderId)
            setRequestProperty("X-YouTube-Client-Version", profile.clientVersion)
            setRequestProperty("Origin", "https://www.youtube.com")
            if (!cookie.isNullOrBlank()) {
                setRequestProperty("Cookie", cookie)
            }
        }
        return try {
            conn.outputStream.use { it.write(body.encodeToByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("InnerTube HTTP $code: ${text.take(180)}")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 10_000
    }
}
