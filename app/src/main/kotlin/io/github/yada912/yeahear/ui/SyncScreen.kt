package io.github.yada912.yeahear.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.core.audio.StereoEqChain
import io.github.yada912.yeahear.core.sync.SyncMessage
import io.github.yada912.yeahear.core.sync.SyncRole
import io.github.yada912.yeahear.engine.YeaHearSystem
import java.util.Locale
import kotlin.math.abs

@UnstableApi
@Composable
fun SyncScreen(system: YeaHearSystem, modifier: Modifier = Modifier) {
    val hud = LocalHud.current
    val sync by system.sync.collectAsStateWithLifecycle()
    var manualHost by remember { mutableStateOf("") }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Multi-Device Sync", style = hud.title)

        // Role selector
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Solo", active = sync.role == SyncRole.OFF, onClick = { system.setSyncRole(SyncRole.OFF) }, modifier = Modifier.weight(1f))
            Pill("Host", active = sync.role == SyncRole.HOST, onClick = { system.setSyncRole(SyncRole.HOST) }, modifier = Modifier.weight(1f))
            Pill("Join", active = sync.role == SyncRole.CLIENT, onClick = { system.setSyncRole(SyncRole.CLIENT) }, modifier = Modifier.weight(1f))
        }

        // Status telemetry card
        Column(Modifier.fillMaxWidth().panel().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(sync.statusText, style = hud.body, color = if (sync.connected) hud.accent else hud.text)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TelemetryBadge("IP ${sync.localIp}")
                TelemetryBadge("PORT ${sync.controlPort}")
                if (sync.role == SyncRole.CLIENT) {
                    TelemetryBadge("RTT ${sync.rttMs} ms")
                    TelemetryBadge(
                        text = "Δ ${"%.1f".format(Locale.US, sync.currentDriftMs)} ms",
                        tint = if (abs(sync.currentDriftMs) < 10.0) hud.accent else hud.warning,
                    )
                }
            }
        }

        if (sync.role == SyncRole.HOST) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Sync Play Now", icon = "play", active = true, onClick = system::syncPlayCurrentNow, modifier = Modifier.weight(1f))
                Pill("Push My EQ All", icon = "eq", onClick = system::pushCurrentEqToAllPeers, modifier = Modifier.weight(1f))
            }

            Text("CONNECTED PEERS (${sync.peers.size})", style = hud.caption)
            if (sync.peers.isEmpty()) {
                Text("Waiting for phones on the same Wi-Fi network...", style = hud.body, color = hud.dim)
            } else {
                sync.peers.forEach { peer ->
                    Column(Modifier.fillMaxWidth().panel(elevated = true).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(peer.deviceName, style = hud.body)
                                Text("${peer.outputName} · EQ: ${peer.eqPresetName}", style = hud.caption)
                            }
                            TelemetryBadge("±${"%.1f".format(Locale.US, abs(peer.driftMs))}ms")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Vol ${(peer.volume01 * 100).toInt()}%", style = hud.number, color = hud.dim)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Slider(
                                value = peer.volume01,
                                onValueChange = { system.sendPeerVolume(peer.peerId, it) },
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = hud.text, activeTrackColor = hud.accent, inactiveTrackColor = hud.outline),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Bal ${StereoEqChain.formatBalanceReadout(peer.balanceDb)}", style = hud.number, color = hud.dim)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Slider(
                                value = peer.balanceDb,
                                onValueChange = { system.sendPeerBalance(peer.peerId, it) },
                                valueRange = StereoEqChain.MIN_BALANCE_DB..StereoEqChain.MAX_BALANCE_DB,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = hud.text, activeTrackColor = hud.leftColor, inactiveTrackColor = hud.outline),
                            )
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StereoEqChain.PRESETS.forEach { preset ->
                                Pill(preset.presetName, active = peer.eqPresetName == preset.presetName, onClick = { system.sendPeerEq(peer.peerId, preset) })
                            }
                        }
                    }
                }
            }
        }

        if (sync.role == SyncRole.CLIENT) {
            Text("DISCOVERED HOSTS (LAN NSD)", style = hud.caption)
            if (sync.discoveredHosts.isEmpty()) {
                Text("No hosts discovered yet. Enter a host IP below to connect directly.", style = hud.body, color = hud.dim)
            } else {
                sync.discoveredHosts.forEach { entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .panel()
                            .clickable { system.connectSyncHost(entry.host, entry.port) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.serviceName, style = hud.body)
                            Text("${entry.host}:${entry.port}", style = hud.caption)
                        }
                        Pill("Connect", active = true, onClick = { system.connectSyncHost(entry.host, entry.port) })
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = manualHost,
                    onValueChange = { manualHost = it },
                    singleLine = true,
                    textStyle = hud.body.copy(color = hud.text),
                    cursorBrush = SolidColor(hud.accent),
                    modifier = Modifier.weight(1f).panel().padding(horizontal = 12.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        if (manualHost.isEmpty()) Text("Host IP (e.g. 192.168.1.42)", style = hud.body, color = hud.dim)
                        inner()
                    },
                )
                Pill("Link", active = true, onClick = {
                    val parts = manualHost.trim().split(":")
                    val host = parts[0]
                    val port = parts.getOrNull(1)?.toIntOrNull() ?: SyncMessage.DEFAULT_CONTROL_PORT
                    system.connectSyncHost(host, port)
                })
            }
        }
    }
}
