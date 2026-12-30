package io.github.yada912.yeahear.core.youtube

import io.github.yada912.yeahear.core.lyrics.LyricLine
import io.github.yada912.yeahear.core.lyrics.LyricsDocument
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

enum class LikeStatus { LIKE, DISLIKE, INDIFFERENT }

enum class YtItemKind { SONG, VIDEO, ALBUM, PLAYLIST, ARTIST, PODCAST }

data class YtChip(
    val title: String,
    val browseId: String? = null,
    val params: String? = null,
    val selected: Boolean = false,
)

data class YtMusicItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: YtItemKind,
    val videoId: String? = null,
    val playlistId: String? = null,
    val browseId: String? = null,
    val artworkUrl: String? = null,
    val durationText: String = "",
    val durationMs: Long = 0L,
    val likeStatus: LikeStatus = LikeStatus.INDIFFERENT,
)

data class YtShelf(
    val title: String,
    val strapline: String = "",
    val moreBrowseId: String? = null,
    val items: List<YtMusicItem>,
)

data class YtBrowsePage(
    val title: String = "",
    val subtitle: String = "",
    val artworkUrl: String? = null,
    val playlistId: String? = null,
    val chips: List<YtChip> = emptyList(),
    val shelves: List<YtShelf> = emptyList(),
    val tracks: List<YtMusicItem> = emptyList(),
    val continuationToken: String? = null,
)

data class YtWatchNext(
    val playingFromTitle: String = "",
    val playlistId: String? = null,
    val tracks: List<YtMusicItem> = emptyList(),
    val automixChips: List<YtChip> = emptyList(),
    val lyricsBrowseId: String? = null,
    val relatedBrowseId: String? = null,
    val currentLikeStatus: LikeStatus = LikeStatus.INDIFFERENT,
)

data class YtUserPlaylist(
    val playlistId: String,
    val title: String,
    val countText: String = "",
    val artworkUrl: String? = null,
)

/**
 * Pure-Kotlin YouTube Music `WEB_REMIX` InnerTube request builders and parsers for Home, Explore,
 * Library, Albums/Playlists, Watch Next (Up Next + automix chips + lyrics/related tabs), and
 * account interactions (like, create/edit playlist, subscribe).
 */
object YtMusicBrowse {
    const val MUSIC_API_BASE = "https://music.youtube.com/youtubei/v1/"
    const val MUSIC_ORIGIN = "https://music.youtube.com"
    const val WEB_REMIX_CLIENT_NAME = "WEB_REMIX"
    const val WEB_REMIX_CLIENT_ID = "67"
    const val WEB_REMIX_VERSION = "1.20250312.01.00"
    const val WEB_REMIX_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"

    const val BROWSE_HOME = "FEmusic_home"
    const val BROWSE_EXPLORE = "FEmusic_explore"
    const val BROWSE_LIBRARY_PLAYLISTS = "FEmusic_liked_playlists"
    const val BROWSE_LIKED_SONGS = "FEmusic_liked_videos"
    const val BROWSE_HISTORY = "FEmusic_history"
    const val BROWSE_LIBRARY_ALBUMS = "FEmusic_liked_albums"
    const val BROWSE_LIBRARY_ARTISTS = "FEmusic_library_corpus_track_artists"

    private val json = Json { ignoreUnknownKeys = true }

    // --- Request Builders ---

    fun buildBrowseBody(
        browseId: String,
        params: String? = null,
        continuation: String? = null,
        visitorData: String = "",
    ): String = buildJsonObject {
        putContext(this, visitorData)
        if (!continuation.isNullOrBlank()) {
            put("continuation", continuation)
        } else {
            put("browseId", browseId)
            if (!params.isNullOrBlank()) put("params", params)
        }
    }.toString()

    fun buildNextBody(
        videoId: String,
        playlistId: String? = null,
        params: String? = null,
        visitorData: String = "",
    ): String = buildJsonObject {
        putContext(this, visitorData)
        put("videoId", videoId)
        if (!playlistId.isNullOrBlank()) put("playlistId", playlistId)
        if (!params.isNullOrBlank()) put("params", params)
        put("enablePersistentPlaylistPanel", true)
        put("isAudioOnly", true)
    }.toString()

    fun buildAccountMenuBody(visitorData: String = ""): String = buildJsonObject {
        putContext(this, visitorData)
    }.toString()

    fun buildLikeBody(videoId: String, visitorData: String = ""): String = buildJsonObject {
        putContext(this, visitorData)
        putJsonObject("target") {
            put("videoId", videoId)
        }
    }.toString()

    fun buildCreatePlaylistBody(
        title: String,
        videoIds: List<String>,
        privacyStatus: String = "PRIVATE",
        visitorData: String = "",
    ): String = buildJsonObject {
        putContext(this, visitorData)
        put("title", title.trim())
        put("privacyStatus", privacyStatus)
        if (videoIds.isNotEmpty()) {
            putJsonArray("videoIds") {
                videoIds.forEach { add(JsonPrimitive(it)) }
            }
        }
    }.toString()

    fun buildEditPlaylistAddBody(
        playlistId: String,
        videoIds: List<String>,
        visitorData: String = "",
    ): String = buildJsonObject {
        putContext(this, visitorData)
        put("playlistId", playlistId.removePrefix("VL"))
        putJsonArray("actions") {
            videoIds.forEach { vid ->
                add(
                    buildJsonObject {
                        put("action", "ACTION_ADD_VIDEO")
                        put("addedVideoId", vid)
                    },
                )
            }
        }
    }.toString()

    fun buildSubscribeBody(channelId: String, visitorData: String = ""): String = buildJsonObject {
        putContext(this, visitorData)
        putJsonArray("channelIds") { add(JsonPrimitive(channelId)) }
    }.toString()

    private fun putContext(builder: kotlinx.serialization.json.JsonObjectBuilder, visitorData: String) {
        builder.putJsonObject("context") {
            putJsonObject("client") {
                put("clientName", WEB_REMIX_CLIENT_NAME)
                put("clientVersion", WEB_REMIX_VERSION)
                put("hl", "en")
                put("gl", "US")
                if (visitorData.isNotBlank()) put("visitorData", visitorData)
            }
        }
    }

    // --- Parsers ---

    fun parseBrowsePage(rawJson: String): YtBrowsePage {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return YtBrowsePage()
        val chips = mutableListOf<YtChip>()
        val shelves = mutableListOf<YtShelf>()
        val tracks = mutableListOf<YtMusicItem>()
        var pageTitle = ""
        var pageSubtitle = ""
        var pageArtwork: String? = null
        var pagePlaylistId: String? = null

        val headerObj = findFirst(root, "musicResponsiveHeaderRenderer")
            ?: findFirst(root, "musicDetailHeaderRenderer")
            ?: findFirst(root, "musicImmersiveHeaderRenderer")
        if (headerObj != null) {
            pageTitle = readText(headerObj["title"])
            pageSubtitle = readText(headerObj["subtitle"]).ifBlank { readText(headerObj["secondSubtitle"]) }
            pageArtwork = readBestThumbnail(headerObj["thumbnail"])
            pagePlaylistId = findEndpointPlaylistId(headerObj)
        }

        val chipObjects = mutableListOf<JsonObject>()
        collectAll(root, "chipCloudChipRenderer", chipObjects)
        for (c in chipObjects) {
            val label = readText(c["text"])
            if (label.isBlank()) continue
            val nav = c["navigationEndpoint"] as? JsonObject
            val browseEp = nav?.get("browseEndpoint") as? JsonObject
            val browseId = browseEp?.str("browseId")
            val params = browseEp?.str("params")
            chips.add(YtChip(label, browseId, params, selected = c.bool("isSelected") == true))
        }

        val carouselObjects = mutableListOf<JsonObject>()
        collectAll(root, "musicCarouselShelfRenderer", carouselObjects)
        for (s in carouselObjects) {
            val header = (s["header"] as? JsonObject)?.get("musicCarouselShelfBasicHeaderRenderer") as? JsonObject
            val title = readText(header?.get("title"))
            val strapline = readText(header?.get("strapline"))
            val moreBrowseId = ((header?.get("moreContentButton") as? JsonObject)
                ?.get("buttonRenderer") as? JsonObject)
                ?.let { it["navigationEndpoint"] as? JsonObject }
                ?.let { it["browseEndpoint"] as? JsonObject }
                ?.str("browseId")
            val items = parseShelfItems(s["contents"] as? JsonArray)
            if (items.isNotEmpty()) {
                shelves.add(YtShelf(title.ifBlank { "Featured" }, strapline, moreBrowseId, items))
            }
        }

        val shelfObjects = mutableListOf<JsonObject>()
        collectAll(root, "musicShelfRenderer", shelfObjects)
        collectAll(root, "musicPlaylistShelfRenderer", shelfObjects)
        for (s in shelfObjects) {
            val title = readText(s["title"])
            val items = parseShelfItems(s["contents"] as? JsonArray)
            if (items.isNotEmpty()) {
                if (title.isNotBlank()) shelves.add(YtShelf(title, items = items))
                tracks.addAll(items)
            }
        }

        val gridObjects = mutableListOf<JsonObject>()
        collectAll(root, "gridRenderer", gridObjects)
        for (g in gridObjects) {
            val items = parseShelfItems(g["items"] as? JsonArray)
            if (items.isNotEmpty()) {
                shelves.add(YtShelf("Items", items = items))
            }
        }

        return YtBrowsePage(
            title = pageTitle,
            subtitle = pageSubtitle,
            artworkUrl = pageArtwork,
            playlistId = pagePlaylistId,
            chips = chips.distinctBy { it.title },
            shelves = shelves,
            tracks = tracks.distinctBy { it.id },
            continuationToken = findContinuation(root),
        )
    }

    fun parseWatchNext(rawJson: String): YtWatchNext {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return YtWatchNext()
        val panel = findFirst(root, "playlistPanelRenderer")
        val playingFromTitle = readText(panel?.get("title"))
        val playlistId = panel?.str("playlistId")

        val tracks = mutableListOf<YtMusicItem>()
        val contents = panel?.get("contents") as? JsonArray
        var currentLike = LikeStatus.INDIFFERENT
        if (contents != null) {
            for (elem in contents) {
                val obj = elem as? JsonObject ?: continue
                val row = obj["playlistPanelVideoRenderer"] as? JsonObject ?: continue
                val videoId = row.str("videoId") ?: continue
                val title = readText(row["title"]).ifBlank { "Untitled" }
                val artist = readText(row["shortBylineText"]).ifBlank { readText(row["longBylineText"]) }
                val durText = readText(row["lengthText"])
                val thumb = readBestThumbnail(row["thumbnail"])
                val like = readLikeStatus(row)
                if (row.bool("selected") == true) {
                    currentLike = like
                }
                tracks.add(
                    YtMusicItem(
                        id = videoId,
                        title = title,
                        subtitle = artist,
                        kind = YtItemKind.SONG,
                        videoId = videoId,
                        playlistId = playlistId,
                        browseId = null,
                        artworkUrl = thumb,
                        durationText = durText,
                        durationMs = InnerTubeModels.parseDurationMs(durText),
                        likeStatus = like,
                    ),
                )
            }
        }

        val chips = mutableListOf<YtChip>()
        val chipObjects = mutableListOf<JsonObject>()
        collectAll(root, "chipCloudChipRenderer", chipObjects)
        for (c in chipObjects) {
            val label = readText(c["text"])
            if (label.isBlank()) continue
            val nav = c["navigationEndpoint"] as? JsonObject
            val queueUpdate = nav?.get("queueUpdateCommand") as? JsonObject
            val watchEp = nav?.get("watchEndpoint") as? JsonObject
            val browseEp = nav?.get("browseEndpoint") as? JsonObject
            val params = queueUpdate?.str("params") ?: watchEp?.str("params") ?: browseEp?.str("params")
            val bId = browseEp?.str("browseId")
            chips.add(YtChip(label, bId, params, selected = c.bool("isSelected") == true))
        }

        var lyricsBrowseId: String? = null
        var relatedBrowseId: String? = null
        val tabs = mutableListOf<JsonObject>()
        collectAll(root, "tabRenderer", tabs)
        for (tab in tabs) {
            val ep = tab["endpoint"] as? JsonObject
            val bId = (ep?.get("browseEndpoint") as? JsonObject)?.str("browseId") ?: continue
            when {
                bId.startsWith("MPLYt") -> lyricsBrowseId = bId
                bId.startsWith("MPTRt") -> relatedBrowseId = bId
            }
        }

        return YtWatchNext(
            playingFromTitle = playingFromTitle,
            playlistId = playlistId,
            tracks = tracks,
            automixChips = chips.distinctBy { it.title },
            lyricsBrowseId = lyricsBrowseId,
            relatedBrowseId = relatedBrowseId,
            currentLikeStatus = currentLike,
        )
    }

    fun parseYtMusicLyrics(rawJson: String, trackId: String): LyricsDocument? {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return null

        val timed = findFirst(root, "timedLyricsModel")
        val timedData = (timed?.get("lyricsData") as? JsonObject)?.get("timedLyricsData") as? JsonArray
            ?: findFirstArray(root, "timedLyricsData")
        if (timedData != null && timedData.isNotEmpty()) {
            val lines = timedData.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val text = obj.str("lyricLine")?.trim().orEmpty()
                val startMs = ((obj["cueRange"] as? JsonObject)?.str("startTimeMilliseconds"))?.toLongOrNull()
                    ?: return@mapNotNull null
                if (text.isEmpty()) null else LyricLine(startMs, text)
            }
            if (lines.isNotEmpty()) {
                return LyricsDocument(trackId, lines.sortedBy { it.timeMs }, isSynced = true, source = "YT Music")
            }
        }

        val shelf = findFirst(root, "musicDescriptionShelfRenderer") ?: return null
        val bodyText = readText(shelf["description"])
        if (bodyText.isBlank()) return null
        val lines = bodyText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { LyricLine(0L, it) }
            .toList()
        if (lines.isEmpty()) return null
        return LyricsDocument(trackId, lines, isSynced = false, source = "YT Music")
    }

    fun parseUserPlaylists(page: YtBrowsePage): List<YtUserPlaylist> {
        val all = page.shelves.flatMap { it.items } + page.tracks
        val seen = LinkedHashMap<String, YtUserPlaylist>()
        for (item in all) {
            if (item.kind != YtItemKind.PLAYLIST) continue
            val rawPid = item.playlistId ?: item.browseId?.removePrefix("VL") ?: continue
            if (rawPid in setOf("LM", "SE", "VLLM", "VLSE")) continue
            if (rawPid !in seen) {
                seen[rawPid] = YtUserPlaylist(
                    playlistId = rawPid.removePrefix("VL"),
                    title = item.title,
                    countText = item.subtitle,
                    artworkUrl = item.artworkUrl,
                )
            }
        }
        return seen.values.toList()
    }

    private fun parseShelfItems(array: JsonArray?): List<YtMusicItem> {
        if (array == null) return emptyList()
        val items = mutableListOf<YtMusicItem>()
        for (elem in array) {
            val obj = elem as? JsonObject ?: continue
            (obj["musicTwoRowItemRenderer"] as? JsonObject)?.let { row ->
                parseTwoRowItem(row)?.let(items::add)
            }
            (obj["musicResponsiveListItemRenderer"] as? JsonObject)?.let { row ->
                parseListItem(row)?.let(items::add)
            }
        }
        return items
    }

    private fun parseTwoRowItem(row: JsonObject): YtMusicItem? {
        val title = readText(row["title"]).ifBlank { return null }
        val subtitle = readText(row["subtitle"])
        val thumb = readBestThumbnail(row["thumbnailRenderer"]) ?: readBestThumbnail(row["thumbnail"])
        val nav = row["navigationEndpoint"] as? JsonObject
        val watchEp = nav?.get("watchEndpoint") as? JsonObject
        val browseEp = nav?.get("browseEndpoint") as? JsonObject
        val videoId = watchEp?.str("videoId")
        val playlistId = watchEp?.str("playlistId")
        val browseId = browseEp?.str("browseId")
        val kind = classifyKind(videoId, browseId, subtitle)
        val id = videoId ?: browseId ?: playlistId ?: title
        return YtMusicItem(
            id = id,
            title = title,
            subtitle = subtitle,
            kind = kind,
            videoId = videoId,
            playlistId = playlistId ?: browseId?.takeIf { it.startsWith("VL") }?.removePrefix("VL"),
            browseId = browseId,
            artworkUrl = thumb,
        )
    }

    private fun parseListItem(row: JsonObject): YtMusicItem? {
        val cols = row["flexColumns"] as? JsonArray ?: return null
        val colTexts = cols.mapNotNull { c ->
            val r = (c as? JsonObject)?.get("musicResponsiveListItemFlexColumnRenderer") as? JsonObject
            readText(r?.get("text")).takeIf { it.isNotBlank() }
        }
        val title = colTexts.firstOrNull() ?: return null
        val subtitle = colTexts.drop(1).joinToString(" · ")
        val thumb = readBestThumbnail(row["thumbnail"])
        val playlistItemData = row["playlistItemData"] as? JsonObject
        val nav = row["navigationEndpoint"] as? JsonObject
        val watchEp = nav?.get("watchEndpoint") as? JsonObject
            ?: findFirst(row, "watchEndpoint")
        val browseEp = nav?.get("browseEndpoint") as? JsonObject
        val videoId = playlistItemData?.str("videoId") ?: watchEp?.str("videoId")
        val browseId = browseEp?.str("browseId")
        val playlistId = watchEp?.str("playlistId") ?: browseId?.takeIf { it.startsWith("VL") }?.removePrefix("VL")
        val fixedCols = row["fixedColumns"] as? JsonArray
        val durText = fixedCols?.firstOrNull()?.let { f ->
            val r = (f as? JsonObject)?.get("musicResponsiveListItemFixedColumnRenderer") as? JsonObject
            readText(r?.get("text"))
        }.orEmpty()
        val kind = classifyKind(videoId, browseId, subtitle)
        val id = videoId ?: browseId ?: playlistId ?: title
        return YtMusicItem(
            id = id,
            title = title,
            subtitle = subtitle,
            kind = kind,
            videoId = videoId,
            playlistId = playlistId,
            browseId = browseId,
            artworkUrl = thumb,
            durationText = durText,
            durationMs = InnerTubeModels.parseDurationMs(durText),
            likeStatus = readLikeStatus(row),
        )
    }

    private fun classifyKind(videoId: String?, browseId: String?, subtitle: String): YtItemKind = when {
        videoId != null && browseId == null -> YtItemKind.SONG
        browseId?.startsWith("MPRE") == true -> YtItemKind.ALBUM
        browseId?.startsWith("UC") == true -> YtItemKind.ARTIST
        browseId?.startsWith("VL") == true || browseId?.startsWith("PL") == true || browseId?.startsWith("RD") == true -> YtItemKind.PLAYLIST
        subtitle.contains("Podcast", ignoreCase = true) || subtitle.contains("Show", ignoreCase = true) -> YtItemKind.PODCAST
        subtitle.contains("Album", ignoreCase = true) -> YtItemKind.ALBUM
        subtitle.contains("Playlist", ignoreCase = true) || subtitle.contains("Mix", ignoreCase = true) -> YtItemKind.PLAYLIST
        videoId != null -> YtItemKind.VIDEO
        else -> YtItemKind.PLAYLIST
    }

    private fun readLikeStatus(obj: JsonObject): LikeStatus {
        val status = findFirst(obj, "likeButtonRenderer")?.str("likeStatus") ?: return LikeStatus.INDIFFERENT
        return when (status.uppercase()) {
            "LIKE" -> LikeStatus.LIKE
            "DISLIKE" -> LikeStatus.DISLIKE
            else -> LikeStatus.INDIFFERENT
        }
    }

    private fun findEndpointPlaylistId(root: JsonElement): String? {
        val watch = findFirst(root, "watchPlaylistEndpoint") ?: findFirst(root, "watchEndpoint")
        return watch?.str("playlistId")
    }

    private fun findContinuation(root: JsonElement): String? =
        findFirst(root, "nextContinuationData")?.str("continuation")
            ?: findFirst(root, "continuationCommand")?.str("token")

    private fun readBestThumbnail(element: JsonElement?): String? {
        val thumbObj = element as? JsonObject ?: return null
        val list = (thumbObj["thumbnails"] as? JsonArray)
            ?: ((thumbObj["musicThumbnailRenderer"] as? JsonObject)?.get("thumbnail") as? JsonObject)?.get("thumbnails") as? JsonArray
            ?: ((thumbObj["croppedSquareThumbnailRenderer"] as? JsonObject)?.get("thumbnail") as? JsonObject)?.get("thumbnails") as? JsonArray
            ?: return null
        return (list.lastOrNull() as? JsonObject)?.str("url")
    }

    private fun readText(element: JsonElement?): String {
        if (element is JsonPrimitive && element.isString) return element.content
        val obj = element as? JsonObject ?: return ""
        obj.str("simpleText")?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return buildString {
            for (r in runs) {
                (r as? JsonObject)?.str("text")?.let(::append)
            }
        }
    }

    private fun findFirst(element: JsonElement, key: String): JsonObject? {
        when (element) {
            is JsonObject -> {
                (element[key] as? JsonObject)?.let { return it }
                for (value in element.values) findFirst(value, key)?.let { return it }
            }
            is JsonArray -> for (item in element) findFirst(item, key)?.let { return it }
            is JsonPrimitive -> Unit
        }
        return null
    }

    private fun findFirstArray(element: JsonElement, key: String): JsonArray? {
        when (element) {
            is JsonObject -> {
                (element[key] as? JsonArray)?.let { return it }
                for (value in element.values) findFirstArray(value, key)?.let { return it }
            }
            is JsonArray -> for (item in element) findFirstArray(item, key)?.let { return it }
            is JsonPrimitive -> Unit
        }
        return null
    }

    private fun collectAll(element: JsonElement, key: String, out: MutableList<JsonObject>) {
        when (element) {
            is JsonObject -> {
                (element[key] as? JsonObject)?.let(out::add)
                for (value in element.values) collectAll(value, key, out)
            }
            is JsonArray -> for (item in element) collectAll(item, key, out)
            is JsonPrimitive -> Unit
        }
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull
}
