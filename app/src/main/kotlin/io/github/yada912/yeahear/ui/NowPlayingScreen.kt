package io.github.yada912.yeahear.ui

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.PlayerTab
import io.github.yada912.yeahear.core.audio.StereoEqChain
import io.github.yada912.yeahear.core.lyrics.LrcParser
import io.github.yada912.yeahear.core.playback.RepeatMode
import io.github.yada912.yeahear.core.sync.SyncRole
import io.github.yada912.yeahear.core.youtube.LikeStatus
import io.github.yada912.yeahear.engine.YeaHearSystem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private enum class PlayerPanel(val label: String) {
    CONTROLS("CONTROLS"),
    UP_NEXT("UP NEXT"),
    LYRICS("LYRICS"),
    RELATED("RELATED"),
}

@UnstableApi
@Composable
fun NowPlayingScreen(
    system: YeaHearSystem,
    navigateTo: (PlayerTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hud = LocalHud.current
    val layout = hud.config.layout
    val context = LocalContext.current

    val playback by system.playback.collectAsStateWithLifecycle()
    val queue by system.queue.collectAsStateWithLifecycle()
    val route by system.outputs.collectAsStateWithLifecycle()
    val profile by system.activeProfile.collectAsStateWithLifecycle()
    val sync by system.sync.collectAsStateWithLifecycle()
    val watchNext by system.watchNext.collectAsStateWithLifecycle()
    val relatedPage by system.relatedPage.collectAsStateWithLifecycle()
    val lyrics by system.lyrics.collectAsStateWithLifecycle()
    val lyricsLoading by system.lyricsLoading.collectAsStateWithLifecycle()
    val likeStatus by system.currentLikeStatus.collectAsStateWithLifecycle()
    val userPlaylists by system.userPlaylists.collectAsStateWithLifecycle()

    var activePanel by remember { mutableStateOf(PlayerPanel.CONTROLS) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val show = { key: String -> key in layout.visibleWidgets }
    val track = playback.currentTrack
    val spacing = when (layout.density) {
        "minimal" -> 18.dp
        "studio" -> 10.dp
        else -> 12.dp
    }

    LaunchedEffect(activePanel, watchNext?.relatedBrowseId) {
        if (activePanel == PlayerPanel.RELATED && relatedPage == null && watchNext?.relatedBrowseId != null) {
            system.loadRelatedTab()
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        // Top status bar: Output & EQ pill + Sync badge + Lockscreen OLED + Settings
        if (show("output_pill") || show("sync_strip")) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (show("output_pill")) {
                    Pill(
                        text = "${route.active.displayName} · ${profile.eq.presetName}",
                        icon = outputIconName(route.active.kind),
                        active = !StereoEqChain.isBypass(profile.eq),
                        onClick = { navigateTo(PlayerTab.EQ) },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (show("sync_strip")) {
                    val syncLabel = when (sync.role) {
                        SyncRole.OFF -> "SOLO"
                        SyncRole.HOST -> "HOST · ${sync.peers.size}"
                        SyncRole.CLIENT -> if (sync.connected) "±${"%.1f".format(Locale.US, abs(sync.currentDriftMs))}ms" else "SYNC..."
                    }
                    Pill(
                        text = syncLabel,
                        icon = "wifi",
                        active = sync.role != SyncRole.OFF && sync.connected,
                        onClick = { navigateTo(PlayerTab.SYNC) },
                    )
                }
                if (hud.config.lockscreen.expandedOledEnabled) {
                    IconRailButton(
                        icon = "lock",
                        active = false,
                        description = "Open expanded OLED lockscreen player",
                        onClick = { context.startActivity(Intent(context, LockscreenPlayerActivity::class.java)) },
                    )
                }
                IconRailButton("gear", false, "Settings") { navigateTo(PlayerTab.SETTINGS) }
            }
        }

        // Main stage: Quick-control rail + Album art (compact when viewing Up Next / Lyrics / Related)
        if (activePanel == PlayerPanel.CONTROLS) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (layout.railPosition == "left") {
                    QuickControlRail(
                        controls = layout.railControls,
                        repeatMode = queue.repeatMode,
                        shuffle = queue.shuffle,
                        onToggleLoop = { system.setRepeatMode(if (queue.repeatMode == RepeatMode.ALL) RepeatMode.OFF else RepeatMode.ALL) },
                        onToggleShuffle = system::toggleShuffle,
                        onToggleRepeatOne = { system.setRepeatMode(if (queue.repeatMode == RepeatMode.ONE) RepeatMode.OFF else RepeatMode.ONE) },
                    )
                }
                if (show("album_art")) {
                    ArtworkCard(
                        seed = track?.id ?: "yea-hear-idle",
                        artworkUrl = track?.artworkUrl,
                        title = track?.title ?: "Album artwork",
                        system = system,
                        isPlaying = playback.isPlaying,
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (layout.railPosition == "right") {
                    QuickControlRail(
                        controls = layout.railControls,
                        repeatMode = queue.repeatMode,
                        shuffle = queue.shuffle,
                        onToggleLoop = { system.setRepeatMode(if (queue.repeatMode == RepeatMode.ALL) RepeatMode.OFF else RepeatMode.ALL) },
                        onToggleShuffle = system::toggleShuffle,
                        onToggleRepeatOne = { system.setRepeatMode(if (queue.repeatMode == RepeatMode.ONE) RepeatMode.OFF else RepeatMode.ONE) },
                    )
                }
            }
        }

        // Track title & artist
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = track?.title ?: "Ready to listen",
                style = hud.headline,
                color = hud.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track?.artist ?: "Browse Home, search YouTube Music, or play the stereo reference tone",
                style = hud.body,
                color = hud.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // YouTube Music interactions row (Like, Dislike, Save/Playlist, Mix)
        if (track != null && !track.isLocalAsset) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconRailButton("thumb_up", likeStatus == LikeStatus.LIKE, "Like") { system.toggleLike() }
                IconRailButton("thumb_down", likeStatus == LikeStatus.DISLIKE, "Dislike") { system.toggleDislike() }
                Pill(
                    text = "Save",
                    icon = "playlist_add",
                    active = showPlaylistPicker,
                    onClick = {
                        showPlaylistPicker = !showPlaylistPicker
                        if (showPlaylistPicker) system.refreshUserPlaylists()
                    },
                )
                Pill("Mix", icon = "radio", onClick = system::startRadioMix)
            }
        }

        // Inline Save / Add-to-Playlist picker
        if (showPlaylistPicker && track != null && !track.isLocalAsset) {
            Column(Modifier.fillMaxWidth().panel(elevated = true).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SAVE TO YOUTUBE MUSIC PLAYLIST", style = hud.caption)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        singleLine = true,
                        textStyle = hud.body.copy(color = hud.text),
                        cursorBrush = SolidColor(hud.accent),
                        modifier = Modifier.weight(1f).panel(color = hud.background).padding(horizontal = 10.dp, vertical = 10.dp),
                        decorationBox = { inner ->
                            if (newPlaylistName.isEmpty()) Text("New playlist name (saves queue)...", style = hud.caption, color = hud.dim)
                            inner()
                        },
                    )
                    Pill("Create", active = true, accentFill = true, onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            system.saveQueueAsPlaylist(newPlaylistName)
                            newPlaylistName = ""
                            showPlaylistPicker = false
                        }
                    })
                }
                if (userPlaylists.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        userPlaylists.forEach { pl ->
                            Pill(pl.title, onClick = {
                                system.addTrackToPlaylist(pl.playlistId, track.id)
                                showPlaylistPicker = false
                            })
                        }
                    }
                }
            }
        }

        // Empty-state quick actions
        if (track == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Home Feed", icon = "home", active = true, onClick = { navigateTo(PlayerTab.HOME) }, modifier = Modifier.weight(1f))
                Pill("Stereo Tone", icon = "tone", onClick = system::playOfflineTestTone, modifier = Modifier.weight(1f))
            }
        }

        // Segmented scene strip (inspired by YouTube Music's UP NEXT / LYRICS / RELATED)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlayerPanel.entries.forEach { panel ->
                Pill(
                    text = panel.label,
                    active = activePanel == panel,
                    onClick = { activePanel = panel },
                )
            }
        }

        when (activePanel) {
            PlayerPanel.CONTROLS -> {
                if (show("telemetry_badges")) {
                    val eqBypass = StereoEqChain.isBypass(profile.eq)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryBadge(track?.codec ?: hud.config.behavior.preferredCodec.uppercase(), tint = hud.text)
                        if ((track?.bitrateKbps ?: 0) > 0) TelemetryBadge("${track!!.bitrateKbps} kbps")
                        TelemetryBadge("${(track?.sampleRateHz ?: 48_000) / 1000} kHz")
                        TelemetryBadge(
                            text = when {
                                eqBypass -> "BYPASS"
                                !profile.eq.linked -> "EQ L/R"
                                else -> "EQ ON"
                            },
                            tint = if (eqBypass) hud.dim else hud.accent,
                            borderColor = if (eqBypass) hud.outline else hud.accent,
                        )
                        if (sync.role == SyncRole.CLIENT && sync.connected) {
                            TelemetryBadge("Δ ${"%.1f".format(Locale.US, sync.currentDriftMs)} ms", tint = if (abs(sync.currentDriftMs) < 10.0) hud.accent else hud.warning)
                        }
                    }
                }
                if (show("waveform")) {
                    WaveformScrubber(track?.id ?: "empty", playback.positionMs, playback.durationMs, layout.waveformStyle, system::seekTo)
                }
                if (show("transport")) {
                    TransportRow(playback.isPlaying, system::skipPrevious, system::togglePlayPause, system::skipNext)
                }
                if (show("balance_slider")) {
                    BalanceSliderCard(profile.eq.balanceDb, system::setBalanceDb)
                }
            }

            PlayerPanel.UP_NEXT -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Playing from", style = hud.caption)
                        Text(watchNext?.playingFromTitle?.ifBlank { "Current queue" } ?: "Current queue", style = hud.body)
                    }
                    Pill("Save", icon = "playlist_add", onClick = { showPlaylistPicker = true })
                }
                if (!watchNext?.automixChips.isNullOrEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        watchNext!!.automixChips.forEach { chip ->
                            Pill(chip.title, active = chip.selected, onClick = { system.applyAutomixChip(chip) })
                        }
                    }
                }
                if (queue.items.isEmpty()) {
                    Text("Queue is empty.", style = hud.body, color = hud.dim)
                } else {
                    queue.items.forEachIndexed { idx, qTrack ->
                        val active = idx == queue.currentIndex
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .panel(elevated = active, border = if (active) hud.accent else hud.outline)
                                .clickable { system.selectQueueIndex(idx) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RemoteThumb(qTrack.artworkUrl, system, 42.dp)
                            Column(Modifier.weight(1f)) {
                                Text(qTrack.title, style = hud.body, color = if (active) hud.accent else hud.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(qTrack.artist, style = hud.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (qTrack.durationMs > 0L) Text(formatTimeMs(qTrack.durationMs), style = hud.number, color = hud.dim)
                        }
                    }
                }
            }

            PlayerPanel.LYRICS -> {
                SpotifyLyricsPanel(
                    doc = lyrics,
                    loading = lyricsLoading,
                    positionMs = playback.positionMs,
                    onSeek = system::seekTo,
                )
            }

            PlayerPanel.RELATED -> {
                val rel = relatedPage
                when {
                    rel == null && watchNext?.relatedBrowseId == null ->
                        Text("No related tracks available for this item.", style = hud.body, color = hud.dim)
                    rel == null ->
                        Text("Loading related tracks...", style = hud.body, color = hud.dim)
                    else -> {
                        rel.shelves.forEach { shelf ->
                            Text(shelf.title, style = hud.title)
                            shelf.items.take(8).forEach { item ->
                                TrackListRow(item, system) {
                                    system.openBrowseItem(item)
                                    activePanel = PlayerPanel.CONTROLS
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyLyricsPanel(
    doc: io.github.yada912.yeahear.core.lyrics.LyricsDocument?,
    loading: Boolean,
    positionMs: Long,
    onSeek: (Long) -> Unit,
) {
    val hud = LocalHud.current
    val listState = rememberLazyListState()

    when {
        loading -> Box(Modifier.fillMaxWidth().height(260.dp).panel(), contentAlignment = Alignment.Center) {
            Text("Searching synced lyrics...", style = hud.body, color = hud.dim)
        }
        doc == null -> Box(Modifier.fillMaxWidth().height(220.dp).panel(), contentAlignment = Alignment.Center) {
            Text("No lyrics found for this track.", style = hud.body, color = hud.dim)
        }
        doc.isInstrumental -> Box(Modifier.fillMaxWidth().height(220.dp).panel(), contentAlignment = Alignment.Center) {
            Text("Instrumental track", style = hud.title, color = hud.dim)
        }
        else -> {
            val activeIdx = if (doc.isSynced) LrcParser.activeLineIndex(doc.lines, positionMs) else -1
            LaunchedEffect(activeIdx) {
                if (doc.isSynced && activeIdx >= 0) {
                    listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
                }
            }
            Column(Modifier.fillMaxWidth().panel(color = hud.background).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TelemetryBadge(
                        text = if (doc.isSynced) "${doc.source} · SYNCED" else "${doc.source} · PLAIN",
                        tint = if (doc.isSynced) hud.accent else hud.dim,
                        borderColor = if (doc.isSynced) hud.accent else hud.outline,
                    )
                    Spacer(Modifier.weight(1f))
                    if (doc.isSynced) Text("TAP LINE TO SEEK", style = hud.caption, color = hud.dim)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(doc.lines) { idx, line ->
                        val isActive = doc.isSynced && idx == activeIdx
                        val isPast = doc.isSynced && idx < activeIdx
                        val alpha = when {
                            !doc.isSynced -> 0.85f
                            isActive -> 1f
                            isPast -> 0.38f
                            else -> 0.62f
                        }
                        Text(
                            text = line.text,
                            style = hud.title.copy(
                                fontSize = if (isActive) 22.sp else 17.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                lineHeight = if (isActive) 28.sp else 23.sp,
                            ),
                            color = if (isActive) hud.text else hud.text,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(alpha)
                                .clickable(enabled = doc.isSynced) { onSeek(line.timeMs) }
                                .padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportRow(
    isPlaying: Boolean,
    onPrev: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
) {
    val hud = LocalHud.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp).panel().clickable(onClick = onPrev), contentAlignment = Alignment.Center) {
            HudIcon("prev", hud.text, size = 22.dp, description = "Previous track")
        }
        Box(Modifier.size(68.dp).clip(CircleShape).background(hud.accent).clickable(onClick = onToggle), contentAlignment = Alignment.Center) {
            HudIcon(if (isPlaying) "pause" else "play", hud.onAccent, size = 28.dp, description = if (isPlaying) "Pause" else "Play")
        }
        Box(Modifier.size(52.dp).panel().clickable(onClick = onNext), contentAlignment = Alignment.Center) {
            HudIcon("next", hud.text, size = 22.dp, description = "Next track")
        }
    }
}

@Composable
private fun QuickControlRail(
    controls: List<String>,
    repeatMode: RepeatMode,
    shuffle: Boolean,
    onToggleLoop: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeatOne: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        controls.forEach { control ->
            when (control) {
                "loop" -> IconRailButton("loop", repeatMode == RepeatMode.ALL, "Loop queue", onToggleLoop)
                "shuffle" -> IconRailButton("shuffle", shuffle, "Shuffle", onToggleShuffle)
                "repeat_one" -> IconRailButton("repeat_one", repeatMode == RepeatMode.ONE, "Repeat one", onToggleRepeatOne)
            }
        }
    }
}

@UnstableApi
@Composable
private fun ArtworkCard(
    seed: String,
    artworkUrl: String?,
    title: String,
    system: YeaHearSystem,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val hud = LocalHud.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = artworkUrl) {
        value = if (artworkUrl.isNullOrBlank()) null else system.artworkLoader.load(artworkUrl)
    }
    val bars = remember(seed) {
        val hash = seed.hashCode()
        List(28) { i -> (0.18 + abs(sin((i + 1) * 0.65 + (hash and 0xFF) * 0.13)) * 0.72).toFloat() }
    }
    Box(
        modifier.panel(color = hud.surface, border = hud.outline, radiusOverride = hud.artworkRadius),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(loaded.asImageBitmap(), contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Canvas(Modifier.fillMaxSize().padding(24.dp)) {
                val centerY = size.height / 2f
                drawCircle(hud.outline.copy(alpha = 0.65f), minOf(size.width, size.height) * 0.44f, Offset(size.width / 2f, centerY), style = Stroke(1.dp.toPx()))
                val gap = size.width / bars.size
                val barW = (gap * 0.48f).coerceAtLeast(2f)
                bars.forEachIndexed { idx, amp ->
                    val barH = size.height * 0.56f * amp
                    val isCenter = idx in (bars.size / 2 - 2)..(bars.size / 2 + 2)
                    drawRoundRect(
                        color = if (isPlaying && isCenter) hud.accent else hud.focus.copy(alpha = if (isPlaying) 0.85f else 0.45f),
                        topLeft = Offset(idx * gap + (gap - barW) / 2f, centerY - barH / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveformScrubber(
    seed: String,
    positionMs: Long,
    durationMs: Long,
    style: String,
    onSeek: (Long) -> Unit,
) {
    val hud = LocalHud.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val waveform = remember(seed) {
        val h = seed.hashCode()
        List(48) { i -> (0.20 + 0.78 * abs(sin(i * 0.42 + (h and 0x7F) * 0.17))).toFloat() }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset -> if (durationMs > 0L) onSeek(((offset.x / size.width).coerceIn(0f, 1f) * durationMs).toLong()) }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (durationMs > 0L) onSeek(((change.position.x / size.width).coerceIn(0f, 1f) * durationMs).toLong())
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val midY = size.height / 2f
                when (style) {
                    "minimal" -> {
                        val h = 3.dp.toPx()
                        drawRoundRect(hud.outline, Offset(0f, midY - h / 2f), Size(size.width, h), CornerRadius(h, h))
                        drawRoundRect(hud.accent, Offset(0f, midY - h / 2f), Size(size.width * progress, h), CornerRadius(h, h))
                        drawCircle(hud.text, 6.dp.toPx(), Offset(size.width * progress, midY))
                    }
                    "line" -> {
                        val path = Path()
                        waveform.forEachIndexed { idx, amp ->
                            val x = idx.toFloat() / waveform.lastIndex * size.width
                            val y = midY - (if (idx % 2 == 0) amp else -amp) * size.height * 0.36f
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, hud.outline, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                        drawLine(hud.accent, Offset(0f, midY), Offset(size.width * progress, midY), strokeWidth = 2.dp.toPx())
                        drawCircle(hud.accent, 5.dp.toPx(), Offset(size.width * progress, midY))
                    }
                    else -> {
                        val step = size.width / waveform.size
                        val barW = (step * 0.56f).coerceAtLeast(2f)
                        waveform.forEachIndexed { idx, amp ->
                            val barH = size.height * 0.82f * amp
                            drawRoundRect(
                                color = if (idx.toFloat() / waveform.size <= progress) hud.accent else hud.outline,
                                topLeft = Offset(idx * step + (step - barW) / 2f, midY - barH / 2f),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(formatTimeMs(positionMs), style = hud.number, color = hud.text)
            Spacer(Modifier.weight(1f))
            Text(formatTimeMs(durationMs), style = hud.number, color = hud.dim)
        }
    }
}

@Composable
fun BalanceSliderCard(balanceDb: Float, onBalanceChange: (Float) -> Unit) {
    val hud = LocalHud.current
    val range = StereoEqChain.MAX_BALANCE_DB
    Column(Modifier.fillMaxWidth().panel().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("L/R BALANCE", style = hud.caption, color = hud.dim)
            Spacer(Modifier.weight(1f))
            Text(
                text = StereoEqChain.formatBalanceReadout(balanceDb),
                style = hud.number,
                color = when {
                    balanceDb < -0.05f -> hud.leftColor
                    balanceDb > 0.05f -> hud.rightColor
                    else -> hud.text
                },
                modifier = Modifier.clickable { onBalanceChange(0f) },
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val norm = ((offset.x / size.width) * 2f - 1f).coerceIn(-1f, 1f)
                        val db = Math.round(norm * range * 2f) / 2f
                        onBalanceChange(if (abs(db) < 0.4f) 0f else db)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val norm = ((change.position.x / size.width) * 2f - 1f).coerceIn(-1f, 1f)
                        val db = Math.round(norm * range * 2f) / 2f
                        onBalanceChange(if (abs(db) < 0.4f) 0f else db)
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val midX = size.width / 2f
                val midY = size.height / 2f
                val trackH = 3.dp.toPx()
                drawRoundRect(hud.outline, Offset(0f, midY - trackH / 2f), Size(size.width, trackH), CornerRadius(trackH, trackH))
                drawLine(hud.focus, Offset(midX, midY - 9.dp.toPx()), Offset(midX, midY + 9.dp.toPx()), 1.5.dp.toPx())
                val norm = (balanceDb / range).coerceIn(-1f, 1f)
                val thumbX = midX + norm * midX
                if (norm < 0f) drawRoundRect(hud.leftColor, Offset(thumbX, midY - trackH / 2f), Size(midX - thumbX, trackH), CornerRadius(trackH, trackH))
                else if (norm > 0f) drawRoundRect(hud.rightColor, Offset(midX, midY - trackH / 2f), Size(thumbX - midX, trackH), CornerRadius(trackH, trackH))
                val thumbColor = if (norm < -0.02f) hud.leftColor else if (norm > 0.02f) hud.rightColor else hud.text
                drawCircle(hud.background, 8.dp.toPx(), Offset(thumbX, midY))
                drawCircle(thumbColor, 6.dp.toPx(), Offset(thumbX, midY))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text("L", style = hud.caption, color = hud.leftColor)
            Spacer(Modifier.weight(1f))
            Text("TAP READOUT TO CENTER", style = hud.caption, color = hud.dim)
            Spacer(Modifier.weight(1f))
            Text("R", style = hud.caption, color = hud.rightColor)
        }
    }
}
