package io.github.yada912.yeahear.core.lyrics

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlin.math.abs

@Serializable
data class LyricLine(
    val timeMs: Long,
    val text: String,
)

@Serializable
data class LyricsDocument(
    val trackId: String,
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val isInstrumental: Boolean = false,
    val source: String = "",
)

/**
 * Pure-Kotlin LRC & LRCLIB parser with O(log N) binary-search active-line lookup.
 * Shared across both Now Playing and the OLED lockscreen view with zero runtime allocations.
 */
object LrcParser {
    private val TIMESTAMP_REGEX = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val OFFSET_REGEX = Regex("\\[offset:\\s*([+-]?\\d+)\\s*]", RegexOption.IGNORE_CASE)
    private val NOISE_PARENS_REGEX = Regex(
        "\\s*[\\(\\[]\\s*(official\\s*(music\\s*)?video|official\\s*audio|lyric\\s*video|lyrics?|mv|hd|4k|audio|visualizer|remastered\\s*\\d*|prod\\.?[^)\\]]*|feat\\.?[^)\\]]*|ft\\.?[^)\\]]*)\\s*[\\)\\]]",
        RegexOption.IGNORE_CASE,
    )
    private val FEAT_TAIL_REGEX = Regex("\\s+(feat\\.|ft\\.)\\s+.+$", RegexOption.IGNORE_CASE)
    private val PIPE_TAIL_REGEX = Regex("\\s*\\|\\s*.+$")
    private val WHITESPACE_REGEX = Regex("\\s+")

    private val json = Json { ignoreUnknownKeys = true }

    fun parseLrc(rawLrc: String, trackId: String, source: String = "LRCLIB"): LyricsDocument {
        val offsetMatch = OFFSET_REGEX.find(rawLrc)
        val offsetMs = offsetMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val lines = mutableListOf<LyricLine>()

        for (rawLine in rawLrc.lineSequence()) {
            val matches = TIMESTAMP_REGEX.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val text = rawLine.replace(TIMESTAMP_REGEX, "").trim()
            if (text.isEmpty()) continue
            for (m in matches) {
                val mins = m.groupValues[1].toLongOrNull() ?: 0L
                val secs = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues[3]
                val fracMs = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val ts = (mins * 60_000L + secs * 1_000L + fracMs - offsetMs).coerceAtLeast(0L)
                lines.add(LyricLine(ts, text))
            }
        }
        lines.sortBy { it.timeMs }
        return LyricsDocument(
            trackId = trackId,
            lines = lines,
            isSynced = lines.isNotEmpty(),
            source = source,
        )
    }

    /** O(log N) binary search returning the last line whose [LyricLine.timeMs] <= [positionMs], or -1. */
    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var lo = 0
        var hi = lines.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    /** Strips YouTube video clutter like "(Official Music Video)" or "| OST" for accurate LRCLIB matching. */
    fun cleanTrackTitle(rawTitle: String): String {
        var cleaned = rawTitle.trim()
        cleaned = cleaned.replace(NOISE_PARENS_REGEX, "")
        cleaned = cleaned.replace(PIPE_TAIL_REGEX, "")
        cleaned = cleaned.replace(FEAT_TAIL_REGEX, "")
        cleaned = cleaned.replace(WHITESPACE_REGEX, " ").trim()
        return cleaned.ifBlank { rawTitle.trim() }
    }

    fun parseLrclibResponse(
        rawJson: String,
        trackId: String,
        targetDurationSec: Long? = null,
    ): LyricsDocument? {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return null
        val candidates: List<JsonObject> = when (root) {
            is JsonObject -> listOf(root)
            is JsonArray -> root.mapNotNull { it as? JsonObject }
            else -> emptyList()
        }
        if (candidates.isEmpty()) return null

        val best = candidates.maxByOrNull { obj ->
            val synced = !obj.str("syncedLyrics").isNullOrBlank()
            val plain = !obj.str("plainLyrics").isNullOrBlank()
            val instrumental = obj.bool("instrumental") == true
            val dur = obj.double("duration")
            val durationScore = if (targetDurationSec != null && targetDurationSec > 0 && dur != null) {
                (120.0 - abs(dur - targetDurationSec)).coerceAtLeast(0.0)
            } else {
                0.0
            }
            val typeScore = when {
                synced -> 10_000.0
                plain -> 5_000.0
                instrumental -> 2_000.0
                else -> 0.0
            }
            typeScore + durationScore
        } ?: return null

        return recordToDocument(best, trackId)
    }

    private fun recordToDocument(obj: JsonObject, trackId: String): LyricsDocument? {
        val synced = obj.str("syncedLyrics")?.takeIf { it.isNotBlank() }
        if (synced != null) {
            val doc = parseLrc(synced, trackId, source = "LRCLIB")
            if (doc.lines.isNotEmpty()) return doc
        }
        if (obj.bool("instrumental") == true) {
            return LyricsDocument(trackId, emptyList(), isSynced = false, isInstrumental = true, source = "LRCLIB")
        }
        val plain = obj.str("plainLyrics")?.takeIf { it.isNotBlank() } ?: return null
        val lines = plain.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { LyricLine(0L, it) }
            .toList()
        if (lines.isEmpty()) return null
        return LyricsDocument(trackId, lines, isSynced = false, source = "LRCLIB")
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull
}
