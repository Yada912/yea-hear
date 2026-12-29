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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.PlayerTab
import io.github.yada912.yeahear.core.audio.StereoEqChain
import io.github.yada912.yeahear.core.playback.RepeatMode
import io.github.yada912.yeahear.core.sync.SyncRole
import io.github.yada912.yeahear.engine.YeaHearSystem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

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

    val show = { key: String -> key in layout.visibleWidgets }
    val track = playback.currentTrack
    val spacing = when (layout.density) {
        "minimal" -> 20.dp
        "studio" -> 10.dp
        else -> 14.dp
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        // Top status bar: Output & EQ profile pill + Sync badge + Lockscreen OLED preview
        if (show("output_pill") || show("sync_strip")) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        onClick = {
                            context.startActivity(Intent(context, LockscreenPlayerActivity::class.java))
                        },
                    )
                }
            }
        }

        // Main stage: Left-hand vertical quick-control rail (or right/hidden via JSON) + Album Art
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
                    onToggleLoop = {
                        system.setRepeatMode(if (queue.repeatMode == RepeatMode.ALL) RepeatMode.OFF else RepeatMode.ALL)
                    },
                    onToggleShuffle = system::toggleShuffle,
                    onToggleRepeatOne = {
                        system.setRepeatMode(if (queue.repeatMode == RepeatMode.ONE) RepeatMode.OFF else RepeatMode.ONE)
                    },
                )
            }

            if (show("album_art")) {
                ArtworkCard(
                    seed = track?.id ?: "yea-hear-idle",
                    artworkUrl = track?.artworkUrl,
                    title = track?.title ?: "Album artwork",
                    system = system,
                    isPlaying = playback.isPlaying,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            if (layout.railPosition == "right") {
                QuickControlRail(
                    controls = layout.railControls,
                    repeatMode = queue.repeatMode,
                    shuffle = queue.shuffle,
                    onToggleLoop = {
                        system.setRepeatMode(if (queue.repeatMode == RepeatMode.ALL) RepeatMode.OFF else RepeatMode.ALL)
                    },
                    onToggleShuffle = system::toggleShuffle,
                    onToggleRepeatOne = {
                        system.setRepeatMode(if (queue.repeatMode == RepeatMode.ONE) RepeatMode.OFF else RepeatMode.ONE)
                    },
                )
            }
        }

        // Monospaced telemetry badge strip
        if (show("telemetry_badges")) {
            val eqBypass = StereoEqChain.isBypass(profile.eq)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryBadge(
                    text = track?.codec ?: hud.config.behavior.preferredCodec.uppercase(),
                    tint = hud.text,
                )
                if ((track?.bitrateKbps ?: 0) > 0) {
                    TelemetryBadge("${track!!.bitrateKbps} kbps")
                }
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
                    TelemetryBadge(
                        text = "Δ ${"%.1f".format(Locale.US, sync.currentDriftMs)} ms",
                        tint = if (abs(sync.currentDriftMs) < 10.0) hud.accent else hud.warning,
                    )
                }
            }
        }

        // Track title & artist
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = track?.title ?: "Ready to listen",
                style = hud.headline,
                color = hud.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track?.artist ?: "Search YouTube or run the offline stereo reference tone",
                style = hud.body,
                color = hud.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Empty-state quick action pills
        if (track == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(
                    text = "Search YouTube",
                    icon = "search",
                    active = true,
                    onClick = { navigateTo(PlayerTab.SEARCH) },
                    modifier = Modifier.weight(1f),
                )
                Pill(
                    text = "Stereo Test Tone",
                    icon = "tone",
                    onClick = system::playOfflineTestTone,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Waveform / Scrubber
        if (show("waveform")) {
            WaveformScrubber(
                seed = track?.id ?: "empty",
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                style = layout.waveformStyle,
                onSeek = system::seekTo,
            )
        }

        // Transport controls
        if (show("transport")) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(52.dp)
                        .panel(elevated = false)
                        .clickable(onClick = system::skipPrevious),
                    contentAlignment = Alignment.Center,
                ) {
                    HudIcon("prev", hud.text, size = 22.dp, description = "Previous track")
                }

                Box(
                    Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(hud.accent)
                        .clickable(onClick = system::togglePlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    HudIcon(
                        name = if (playback.isPlaying) "pause" else "play",
                        tint = hud.onAccent,
                        size = 28.dp,
                        description = if (playback.isPlaying) "Pause" else "Play",
                    )
                }

                Box(
                    Modifier
                        .size(52.dp)
                        .panel(elevated = false)
                        .clickable(onClick = system::skipNext),
                    contentAlignment = Alignment.Center,
                ) {
                    HudIcon("next", hud.text, size = 22.dp, description = "Next track")
                }
            }
        }

        // Compact L/R Gain Balance slider with exact dB readout
        if (show("balance_slider")) {
            BalanceSliderCard(
                balanceDb = profile.eq.balanceDb,
                onBalanceChange = system::setBalanceDb,
            )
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
                "loop" -> IconRailButton(
                    icon = "loop",
                    active = repeatMode == RepeatMode.ALL,
                    description = "Loop queue",
                    onClick = onToggleLoop,
                )
                "shuffle" -> IconRailButton(
                    icon = "shuffle",
                    active = shuffle,
                    description = "Shuffle",
                    onClick = onToggleShuffle,
                )
                "repeat_one" -> IconRailButton(
                    icon = "repeat_one",
                    active = repeatMode == RepeatMode.ONE,
                    description = "Repeat one",
                    onClick = onToggleRepeatOne,
                )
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
        List(28) { i ->
            val raw = abs(sin((i + 1) * 0.65 + (hash and 0xFF) * 0.13))
            (0.18 + raw * 0.72).toFloat()
        }
    }
    Box(
        modifier
            .panel(color = hud.surface, border = hud.outline, radiusOverride = hud.artworkRadius),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Canvas(Modifier.fillMaxSize().padding(24.dp)) {
                val w = size.width
                val h = size.height
                val centerY = h / 2f
                // Subtle concentric ring framing for studio precision
                drawCircle(
                    color = hud.outline.copy(alpha = 0.65f),
                    radius = minOf(w, h) * 0.44f,
                    center = Offset(w / 2f, centerY),
                    style = Stroke(width = 1.dp.toPx()),
                )
                val gap = w / bars.size
                val barW = (gap * 0.48f).coerceAtLeast(2f)
                bars.forEachIndexed { idx, amp ->
                    val barH = h * 0.56f * amp
                    val x = idx * gap + (gap - barW) / 2f
                    val isCenter = idx in (bars.size / 2 - 2)..(bars.size / 2 + 2)
                    drawRoundRect(
                        color = if (isPlaying && isCenter) hud.accent else hud.focus.copy(alpha = if (isPlaying) 0.85f else 0.45f),
                        topLeft = Offset(x, centerY - barH / 2f),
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
        List(48) { i ->
            (0.20 + 0.78 * abs(sin(i * 0.42 + (h and 0x7F) * 0.17))).toFloat()
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L) {
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeek((frac * durationMs).toLong())
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (durationMs > 0L) {
                            val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                            onSeek((frac * durationMs).toLong())
                        }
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
                            val x = idx.toFloat() / (waveform.lastIndex) * size.width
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
                            val frac = idx.toFloat() / waveform.size
                            val barH = size.height * 0.82f * amp
                            drawRoundRect(
                                color = if (frac <= progress) hud.accent else hud.outline,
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
fun BalanceSliderCard(
    balanceDb: Float,
    onBalanceChange: (Float) -> Unit,
) {
    val hud = LocalHud.current
    val range = StereoEqChain.MAX_BALANCE_DB
    Column(
        Modifier
            .fillMaxWidth()
            .panel()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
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
                drawRoundRect(
                    color = hud.outline,
                    topLeft = Offset(0f, midY - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(trackH, trackH),
                )
                // Center detent tick
                drawLine(hud.focus, Offset(midX, midY - 9.dp.toPx()), Offset(midX, midY + 9.dp.toPx()), 1.5.dp.toPx())

                val norm = (balanceDb / range).coerceIn(-1f, 1f)
                val thumbX = midX + norm * midX
                if (norm < 0f) {
                    drawRoundRect(
                        color = hud.leftColor,
                        topLeft = Offset(thumbX, midY - trackH / 2f),
                        size = Size(midX - thumbX, trackH),
                        cornerRadius = CornerRadius(trackH, trackH),
                    )
                } else if (norm > 0f) {
                    drawRoundRect(
                        color = hud.rightColor,
                        topLeft = Offset(midX, midY - trackH / 2f),
                        size = Size(thumbX - midX, trackH),
                        cornerRadius = CornerRadius(trackH, trackH),
                    )
                }
                val thumbColor = when {
                    norm < -0.02f -> hud.leftColor
                    norm > 0.02f -> hud.rightColor
                    else -> hud.text
                }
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
