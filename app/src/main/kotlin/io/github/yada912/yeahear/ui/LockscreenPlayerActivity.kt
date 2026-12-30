package io.github.yada912.yeahear.ui

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.YeaHearApp
import io.github.yada912.yeahear.core.audio.StereoEqChain
import io.github.yada912.yeahear.core.lyrics.LrcParser
import io.github.yada912.yeahear.engine.YeaHearSystem
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Expanded pure-black OLED Always-On Player view displayed above the lockscreen.
 * Includes subtle periodic anti-burn-in pixel shift and one-tap EQ preset switching.
 */
@UnstableApi
class LockscreenPlayerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        val system = (application as YeaHearApp).system
        setContent {
            val cfg by system.config.collectAsStateWithLifecycle()
            YeaHearTheme(cfg) {
                ExpandedOledLockscreen(
                    system = system,
                    onKeepScreenOn = { keep ->
                        if (keep) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    },
                    onClose = ::finish,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as YeaHearApp).system.onUiForegroundChanged(true)
    }

    override fun onStop() {
        (application as YeaHearApp).system.onUiForegroundChanged(false)
        super.onStop()
    }
}

@UnstableApi
@Composable
private fun ExpandedOledLockscreen(
    system: YeaHearSystem,
    onKeepScreenOn: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val hud = LocalHud.current
    val ls = hud.config.lockscreen
    val playback by system.playback.collectAsStateWithLifecycle()
    val profile by system.activeProfile.collectAsStateWithLifecycle()
    val route by system.outputs.collectAsStateWithLifecycle()
    val lyrics by system.lyrics.collectAsStateWithLifecycle()

    LaunchedEffect(playback.isPlaying) {
        onKeepScreenOn(playback.isPlaying)
    }

    var clockText by remember { mutableStateOf("") }
    var shift by remember { mutableStateOf(IntOffset.Zero) }

    LaunchedEffect(ls.oledBurnInShift) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        var tick = 0
        while (true) {
            clockText = fmt.format(Date())
            if (ls.oledBurnInShift) {
                shift = when (tick % 4) {
                    0 -> IntOffset(0, 0)
                    1 -> IntOffset(6, 4)
                    2 -> IntOffset(-6, 6)
                    else -> IntOffset(4, -5)
                }
            }
            tick++
            delay(30_000L)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(hud.background)
            .padding(24.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .offset { shift }
                .alpha(ls.dimAlpha),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TelemetryBadge("${route.active.displayName} · ${StereoEqChain.formatBalanceReadout(profile.eq.balanceDb)}")
                Spacer(Modifier.weight(1f))
                Pill(
                    text = "Lyrics",
                    icon = "lyrics",
                    active = ls.showLyrics,
                    onClick = { system.updateConfig { it.copy(lockscreen = it.lockscreen.copy(showLyrics = !it.lockscreen.showLyrics)) } },
                )
                IconRailButton("close", false, "Exit OLED view", onClose)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (ls.showClock) {
                    Text(
                        text = clockText,
                        style = hud.number.copy(fontSize = 54.sp),
                        color = hud.text,
                    )
                }
                Text(
                    text = playback.currentTrack?.title ?: "No track active",
                    style = hud.headline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = playback.currentTrack?.artist ?: "",
                    style = hud.body,
                    color = hud.dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Optional Spotify-style minimal 3-line synced focus block on OLED lockscreen
                val doc = lyrics
                if (ls.showLyrics && doc != null && doc.lines.isNotEmpty() && !doc.isInstrumental) {
                    val activeIdx = if (doc.isSynced) {
                        LrcParser.activeLineIndex(doc.lines, playback.positionMs).coerceAtLeast(0)
                    } else {
                        0
                    }
                    Column(
                        Modifier.fillMaxWidth().padding(top = 12.dp, start = 8.dp, end = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (activeIdx > 0) {
                            Text(
                                text = doc.lines[activeIdx - 1].text,
                                style = hud.label,
                                color = hud.dim.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = doc.lines[activeIdx].text,
                            style = hud.title.copy(fontWeight = FontWeight.Bold),
                            color = hud.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        if (activeIdx + 1 < doc.lines.size) {
                            Text(
                                text = doc.lines[activeIdx + 1].text,
                                style = hud.label,
                                color = hud.dim.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                // Minimal hairline progress bar with monospaced timestamps
                val progress = if (playback.durationMs > 0L) {
                    (playback.positionMs.toFloat() / playback.durationMs).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Canvas(Modifier.fillMaxWidth().height(3.dp)) {
                        val h = size.height
                        drawRoundRect(hud.outline, Offset.Zero, Size(size.width, h), CornerRadius(h, h))
                        if (progress > 0f) {
                            drawRoundRect(hud.accent, Offset.Zero, Size(size.width * progress, h), CornerRadius(h, h))
                        }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        Text(formatTimeMs(playback.positionMs), style = hud.number, color = hud.dim)
                        Spacer(Modifier.weight(1f))
                        Text(formatTimeMs(playback.durationMs), style = hud.number, color = hud.dim)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(56.dp).panel().clickable(onClick = system::skipPrevious), contentAlignment = Alignment.Center) {
                        HudIcon("prev", hud.text, 22.dp)
                    }
                    Box(
                        Modifier.size(72.dp).clip(CircleShape).background(hud.accent).clickable(onClick = system::togglePlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        HudIcon(if (playback.isPlaying) "pause" else "play", hud.onAccent, 30.dp)
                    }
                    Box(Modifier.size(56.dp).panel().clickable(onClick = system::skipNext), contentAlignment = Alignment.Center) {
                        HudIcon("next", hud.text, 22.dp)
                    }
                }

                if (ls.showQuickEqPresets) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("QUICK EQ PRESETS", style = hud.caption)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StereoEqChain.PRESETS.forEach { preset ->
                                Pill(
                                    text = preset.presetName,
                                    active = profile.eq.presetName == preset.presetName,
                                    onClick = { system.selectPreset(preset) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
