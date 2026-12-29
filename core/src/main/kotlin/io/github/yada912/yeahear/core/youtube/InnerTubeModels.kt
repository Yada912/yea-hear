package io.github.yada912.yeahear.core.youtube

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Pure-Kotlin YouTube InnerTube request builders & audio-only parsers.
 * Keeps HTTP transport out of :core so stream selection, URL parsing, and expiry checks are
 * fully unit-tested on the JVM without network access or NewPipeExtractor bloat.
 */
enum class InnerTubeClientProfile(
    val clientName: String,
    val clientVersion: String,
    val clientNameHeaderId: String,
    val userAgent: String,
    val extraDeviceFields: Map<String, String> = emptyMap(),
) {
    ANDROID_VR(
        clientName = "ANDROID_VR",
        clientVersion = "1.60.19",
        clientNameHeaderId = "28",
        userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
        extraDeviceFields = mapOf("deviceMake" to "Oculus", "deviceModel" to "Quest 3", "osName" to "Android", "osVersion" to "12L"),
    ),
    IOS(
        clientName = "IOS",
        clientVersion = "19.45.4",
        clientNameHeaderId = "5",
        userAgent = "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X)",
        extraDeviceFields = mapOf("deviceMake" to "Apple", "deviceModel" to "iPhone16,2", "osName" to "iPhone", "osVersion" to "18.1.0.22B83"),
    ),
    ANDROID_MUSIC(
        clientName = "ANDROID_MUSIC",
        clientVersion = "7.27.52",
        clientNameHeaderId = "21",
        userAgent = "com.google.android.apps.youtube.music/7.27.52 (Linux; U; Android 14) gzip",
        extraDeviceFields = mapOf("osName" to "Android", "osVersion" to "14"),
    ),
    WEB(
        clientName = "WEB",
        clientVersion = "2.20250115.01.00",
        clientNameHeaderId = "1",
        userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
    ),
}

data class SearchResultItem(
    val videoId: String,
    val title: String,
    val artist: String,
    val durationText: String,
    val durationMs: Long,
    val artworkUrl: String?,
)

data class ResolvedAudioStream(
    val videoId: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val streamUrl: String,
    val mimeType: String,
    val codec: String,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val expiresAtEpochSec: Long,
    val sourceClient: InnerTubeClientProfile,
)

object InnerTubeModels {
    const val SEARCH_ENDPOINT = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false"
    const val PLAYER_ENDPOINT = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"

    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val URL_ID_PATTERNS = listOf(
        Regex("[?&]v=([A-Za-z0-9_-]{11})"),
        Regex("youtu\\.be/([A-Za-z0-9_-]{11})"),
        Regex("/shorts/([A-Za-z0-9_-]{11})"),
        Regex("/embed/([A-Za-z0-9_-]{11})"),
        Regex("/live/([A-Za-z0-9_-]{11})"),
    )
    private val EXPIRE_PARAM_REGEX = Regex("[?&]expire=(\\d+)")

    private val json = Json { ignoreUnknownKeys = true }

    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        if (VIDEO_ID_REGEX.matches(trimmed)) return trimmed
        for (pattern in URL_ID_PATTERNS) {
            val match = pattern.find(trimmed)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    fun buildSearchBody(query: String, profile: InnerTubeClientProfile = InnerTubeClientProfile.WEB): String =
        buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", profile.clientName)
                    put("clientVersion", profile.clientVersion)
                    put("hl", "en")
                    put("gl", "US")
                    profile.extraDeviceFields.forEach { (k, v) -> put(k, v) }
                }
            }
            put("query", query.trim())
            // Filter loosely for videos (avoid channels/playlists cluttering audio results)
            put("params", "EgIQAQ%3D%3D")
        }.toString()

    fun buildPlayerBody(videoId: String, profile: InnerTubeClientProfile = InnerTubeClientProfile.ANDROID_VR): String =
        buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", profile.clientName)
                    put("clientVersion", profile.clientVersion)
                    put("hl", "en")
                    put("gl", "US")
                    profile.extraDeviceFields.forEach { (k, v) -> put(k, v) }
                }
            }
            put("videoId", videoId.trim())
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }.toString()

    fun parseSearchResponse(rawJson: String): List<SearchResultItem> {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return emptyList()
        val found = LinkedHashMap<String, SearchResultItem>()
        collectVideoRenderers(root, found)
        return found.values.toList()
    }

    private fun collectVideoRenderers(element: JsonElement, out: MutableMap<String, SearchResultItem>) {
        when (element) {
            is JsonObject -> {
                val renderer = element["videoRenderer"]?.jsonObjectOrNull()
                if (renderer != null) {
                    val id = renderer["videoId"]?.stringOrNull()
                    if (id != null && VIDEO_ID_REGEX.matches(id) && id !in out) {
                        val title = readText(renderer["title"]).ifBlank { "Untitled" }
                        val artist = readText(renderer["ownerText"]).ifBlank {
                            readText(renderer["longBylineText"]).ifBlank {
                                readText(renderer["shortBylineText"]).ifBlank { "YouTube" }
                            }
                        }
                        val durText = readText(renderer["lengthText"])
                        val thumb = renderer["thumbnail"]?.jsonObjectOrNull()
                            ?.get("thumbnails")?.jsonArrayOrNull()
                            ?.lastOrNull()?.jsonObjectOrNull()
                            ?.get("url")?.stringOrNull()
                        out[id] = SearchResultItem(
                            videoId = id,
                            title = title,
                            artist = artist,
                            durationText = durText,
                            durationMs = parseDurationMs(durText),
                            artworkUrl = thumb,
                        )
                    }
                }
                for (value in element.values) {
                    collectVideoRenderers(value, out)
                }
            }
            is JsonArray -> {
                for (item in element) {
                    collectVideoRenderers(item, out)
                }
            }
            is JsonPrimitive -> Unit
        }
    }

    fun parsePlayerAudioStream(
        rawJson: String,
        preferredCodec: String = "opus",
        sourceClient: InnerTubeClientProfile = InnerTubeClientProfile.ANDROID_VR,
    ): ResolvedAudioStream? {
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
        val streamingData = root["streamingData"]?.jsonObjectOrNull() ?: return null
        val formats = streamingData["adaptiveFormats"]?.jsonArrayOrNull() ?: return null

        val details = root["videoDetails"]?.jsonObjectOrNull()
        val videoId = details?.get("videoId")?.stringOrNull() ?: ""
        val title = details?.get("title")?.stringOrNull() ?: "Untitled"
        val artist = details?.get("author")?.stringOrNull() ?: "YouTube"
        val durationMs = (details?.get("lengthSeconds")?.stringOrNull()?.toLongOrNull() ?: 0L) * 1000L
        val artworkUrl = details?.get("thumbnail")?.jsonObjectOrNull()
            ?.get("thumbnails")?.jsonArrayOrNull()
            ?.lastOrNull()?.jsonObjectOrNull()
            ?.get("url")?.stringOrNull()

        val candidates = formats.mapNotNull { elem ->
            val obj = elem.jsonObjectOrNull() ?: return@mapNotNull null
            val mime = obj["mimeType"]?.stringOrNull() ?: return@mapNotNull null
            if (!mime.startsWith("audio/", ignoreCase = true)) return@mapNotNull null
            val url = obj["url"]?.stringOrNull() ?: return@mapNotNull null
            val bitrate = obj["averageBitrate"]?.intOrNull() ?: obj["bitrate"]?.intOrNull() ?: 0
            val sampleRate = obj["audioSampleRate"]?.stringOrNull()?.toIntOrNull()
                ?: obj["audioSampleRate"]?.intOrNull()
                ?: 48_000
            val codec = when {
                mime.contains("opus", ignoreCase = true) -> "OPUS"
                mime.contains("mp4a", ignoreCase = true) || mime.contains("mp4", ignoreCase = true) -> "AAC"
                else -> mime.substringAfter("audio/").substringBefore(';').uppercase()
            }
            Candidate(url, mime, codec, bitrate, sampleRate)
        }

        val wantOpus = preferredCodec.equals("opus", ignoreCase = true)
        val best = candidates.maxByOrNull { c ->
            val codecBonus = when {
                wantOpus && c.codec == "OPUS" -> 1_000_000
                !wantOpus && c.codec == "AAC" -> 1_000_000
                else -> 0
            }
            // Prefer high-efficiency streaming audio around 128-192 kbps; cap extreme anomalies.
            val bitrateScore = c.bitrate.coerceAtMost(256_000)
            codecBonus + bitrateScore
        } ?: return null

        return ResolvedAudioStream(
            videoId = videoId,
            title = title,
            artist = artist,
            durationMs = durationMs,
            artworkUrl = artworkUrl,
            streamUrl = best.url,
            mimeType = best.mime,
            codec = best.codec,
            bitrateKbps = (best.bitrate / 1000).coerceAtLeast(0),
            sampleRateHz = best.sampleRate,
            expiresAtEpochSec = parseExpiryEpochSec(best.url),
            sourceClient = sourceClient,
        )
    }

    fun parsePlayabilityError(rawJson: String): String? {
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
        val ps = root["playabilityStatus"]?.jsonObjectOrNull() ?: return null
        val status = ps["status"]?.stringOrNull() ?: return null
        if (status.equals("OK", ignoreCase = true)) return null
        val reason = ps["reason"]?.stringOrNull()?.trim().orEmpty()
        return if (reason.isNotEmpty()) "$status: $reason" else status
    }

    fun parseExpiryEpochSec(url: String): Long =
        EXPIRE_PARAM_REGEX.find(url)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L

    fun needsStreamRefresh(expiresAtEpochSec: Long, nowEpochSec: Long, marginSec: Long = 300L): Boolean =
        expiresAtEpochSec > 0L && (nowEpochSec + marginSec) >= expiresAtEpochSec

    fun parseDurationMs(text: String): Long {
        if (text.isBlank()) return 0L
        val parts = text.trim().split(':').mapNotNull { it.toLongOrNull() }
        if (parts.isEmpty()) return 0L
        var seconds = 0L
        for (part in parts) {
            seconds = seconds * 60L + part
        }
        return seconds * 1000L
    }

    private fun readText(element: JsonElement?): String {
        val obj = element?.jsonObjectOrNull() ?: return ""
        obj["simpleText"]?.stringOrNull()?.let { return it }
        val runs = obj["runs"]?.jsonArrayOrNull() ?: return ""
        return buildString {
            for (r in runs) {
                r.jsonObjectOrNull()?.get("text")?.stringOrNull()?.let(::append)
            }
        }
    }

    private fun JsonElement.jsonObjectOrNull(): JsonObject? = this as? JsonObject
    private fun JsonElement.jsonArrayOrNull(): JsonArray? = this as? JsonArray
    private fun JsonElement.stringOrNull(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content ?: (this as? JsonPrimitive)?.content
    private fun JsonElement.intOrNull(): Int? = (this as? JsonPrimitive)?.intOrNull ?: (this as? JsonPrimitive)?.longOrNull?.toInt()

    private data class Candidate(
        val url: String,
        val mime: String,
        val codec: String,
        val bitrate: Int,
        val sampleRate: Int,
    )
}
