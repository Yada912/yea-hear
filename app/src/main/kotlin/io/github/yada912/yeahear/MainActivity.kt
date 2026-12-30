package io.github.yada912.yeahear

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.engine.playback.PlaybackEngineHolder
import io.github.yada912.yeahear.ui.EqualizerScreen
import io.github.yada912.yeahear.ui.HomeFeedScreen
import io.github.yada912.yeahear.ui.HudIcon
import io.github.yada912.yeahear.ui.IconRailButton
import io.github.yada912.yeahear.ui.LocalHud
import io.github.yada912.yeahear.ui.NowPlayingScreen
import io.github.yada912.yeahear.ui.RemoteThumb
import io.github.yada912.yeahear.ui.SearchQueueScreen
import io.github.yada912.yeahear.ui.SettingsScreen
import io.github.yada912.yeahear.ui.SyncScreen
import io.github.yada912.yeahear.ui.YeaHearTheme
import io.github.yada912.yeahear.ui.panel
import kotlinx.coroutines.delay

@UnstableApi
class MainActivity : ComponentActivity() {
    private val openPlayerTrigger = mutableStateOf(0)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { /* Permissions are best-effort; playback still works if declined. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAudioRuntimePermissions()
        if (intent?.getBooleanExtra(PlaybackEngineHolder.EXTRA_OPEN_PLAYER, false) == true) {
            openPlayerTrigger.value++
        }
        val system = (application as YeaHearApp).system
        setContent {
            val config by system.config.collectAsStateWithLifecycle()
            val openSignal by openPlayerTrigger
            YeaHearTheme(config) {
                YeaHearRoot(system, openPlayerSignal = openSignal)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(PlaybackEngineHolder.EXTRA_OPEN_PLAYER, false)) {
            openPlayerTrigger.value++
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

    private fun requestAudioRuntimePermissions() {
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }
}

@UnstableApi
@Composable
private fun YeaHearRoot(
    system: io.github.yada912.yeahear.engine.YeaHearSystem,
    openPlayerSignal: Int,
) {
    val hud = LocalHud.current
    val playback by system.playback.collectAsStateWithLifecycle()
    var activeTab by remember { mutableStateOf(PlayerTab.NOW_PLAYING) }

    LaunchedEffect(openPlayerSignal) {
        if (openPlayerSignal > 0) activeTab = PlayerTab.NOW_PLAYING
    }

    playback.message?.let {
        LaunchedEffect(it) {
            delay(3_200L)
            system.clearMessage()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(hud.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val contentModifier = Modifier.weight(1f).fillMaxWidth()
        when (activeTab) {
            PlayerTab.HOME -> HomeFeedScreen(system, navigateTo = { activeTab = it }, modifier = contentModifier)
            PlayerTab.NOW_PLAYING -> NowPlayingScreen(system, navigateTo = { activeTab = it }, modifier = contentModifier)
            PlayerTab.EQ -> EqualizerScreen(system, modifier = contentModifier)
            PlayerTab.SEARCH -> SearchQueueScreen(system, modifier = contentModifier)
            PlayerTab.SYNC -> SyncScreen(system, modifier = contentModifier)
            PlayerTab.SETTINGS -> SettingsScreen(system, modifier = contentModifier)
        }

        playback.message?.let { msg ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .panel(elevated = true, border = hud.accent)
                    .clickable(onClick = system::clearMessage)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(msg, style = hud.label, color = hud.text)
            }
        }

        // Persistent Mini-Player bar when browsing away from Now Playing
        val miniTrack = playback.currentTrack
        if (activeTab != PlayerTab.NOW_PLAYING && miniTrack != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(hud.surfaceElevated)
                    .clickable { activeTab = PlayerTab.NOW_PLAYING }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RemoteThumb(miniTrack.artworkUrl, system, 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(miniTrack.title, style = hud.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(miniTrack.artist, style = hud.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconRailButton(if (playback.isPlaying) "pause" else "play", active = true, description = "Play/Pause") {
                    system.togglePlayPause()
                }
                IconRailButton("next", active = false, description = "Next") {
                    system.skipNext()
                }
            }
        }

        // Minimal tonal OLED bottom navigation bar (5 primary tabs; Settings is in top bar)
        Row(
            Modifier
                .fillMaxWidth()
                .background(hud.surface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerTab.entries.filter { it.showInNav }.forEach { tab ->
                val selected = tab == activeTab
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { activeTab = tab }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    HudIcon(
                        name = tab.icon,
                        tint = if (selected) hud.accent else hud.dim,
                        size = 19.dp,
                        description = tab.label,
                    )
                    Text(
                        text = tab.label,
                        style = hud.caption,
                        color = if (selected) hud.accent else hud.dim,
                    )
                }
            }
        }
    }
}
