package io.github.yada912.yeahear.ui

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.core.config.PlayerConfig
import io.github.yada912.yeahear.core.config.PlayerConfigCodec
import io.github.yada912.yeahear.engine.YeaHearSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val ACCENTS = listOf("#00E676", "#64D2FF", "#FF9F0A", "#FF453A", "#FFD60A", "#BF5AF2", "#F2F2F5")

@UnstableApi
@Composable
fun SettingsScreen(system: YeaHearSystem, modifier: Modifier = Modifier) {
    val hud = LocalHud.current
    val config = hud.config
    val context = LocalContext.current
    val set = system::updateConfig
    val account by system.account.collectAsStateWithLifecycle()
    var showCookiePaste by remember { mutableStateOf(false) }
    var rawCookie by remember { mutableStateOf("") }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings & Modular UI", style = hud.title)

        SettingsSection("YouTube Music Account") {
            if (account != null) {
                Text(
                    text = "Linked: ${account!!.accountName.ifBlank { "Active session" }} ${account!!.accountHandle}".trim(),
                    style = hud.body,
                    color = hud.accent,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Refresh Feed", icon = "refresh", active = true, onClick = { system.loadHome(); system.refreshUserPlaylists() })
                    Pill("Sign Out", icon = "close", onClick = system::signOutAccount)
                }
            } else {
                Text("Link your YouTube Music account to unlock personalized Home, Library, Liked Songs, playlists, and radio mixes.", style = hud.label, color = hud.dim)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Sign In (WebView)", icon = "user", active = true, accentFill = true, onClick = {
                        context.startActivity(Intent(context, YtMusicLoginActivity::class.java))
                    })
                    Pill("Paste Cookie", onClick = { showCookiePaste = !showCookiePaste })
                }
            }
            if (showCookiePaste) {
                BasicTextField(
                    value = rawCookie,
                    onValueChange = { rawCookie = it },
                    textStyle = hud.number.copy(color = hud.text),
                    cursorBrush = SolidColor(hud.accent),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp, max = 120.dp).background(hud.background).border(hud.line, hud.outline).padding(8.dp),
                    decorationBox = { inner ->
                        if (rawCookie.isEmpty()) Text("Paste Cookie header containing SAPISID / __Secure-3PAPISID...", style = hud.caption, color = hud.dim)
                        inner()
                    },
                )
                Pill("Save Session", active = true, onClick = {
                    system.saveAccountSession(rawCookie)
                    rawCookie = ""
                    showCookiePaste = false
                })
            }
        }

        SettingsSection("Look & Accent") {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                ACCENTS.forEach { hex ->
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { set { it.copy(theme = it.theme.copy(accent = hex)) } }
                            .semantics { contentDescription = "Accent $hex" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .background(Hud.color(hex), CircleShape)
                                .border(2.dp, if (config.theme.accent.equals(hex, ignoreCase = true)) hud.focus else hud.background, CircleShape),
                        )
                    }
                }
            }
            SettingRange("Text size", config.typography.textScale, 0.8f..1.5f) { v -> set { it.copy(typography = it.typography.copy(textScale = v)) } }
            SettingRange("Corner radius", config.geometry.cornerRadiusDp, 0f..28f) { v -> set { it.copy(geometry = it.geometry.copy(cornerRadiusDp = v)) } }
            SettingRange("Outline width", config.geometry.outlineWidthDp, 0.5f..2.5f) { v -> set { it.copy(geometry = it.geometry.copy(outlineWidthDp = v)) } }
            SettingRange("Icon stroke", config.geometry.iconStrokeDp, 1f..3f) { v -> set { it.copy(geometry = it.geometry.copy(iconStrokeDp = v)) } }
            SettingChoice(PlayerConfigCodec.LABELS.toList(), config.typography.labels) { v -> set { it.copy(typography = it.typography.copy(labels = v)) } }
        }

        SettingsSection("Now Playing Layout") {
            Text("Density", style = hud.caption)
            SettingChoice(PlayerConfigCodec.DENSITIES.toList(), config.layout.density) { v -> set { it.copy(layout = it.layout.copy(density = v)) } }
            Text("Quick-control rail position", style = hud.caption)
            SettingChoice(PlayerConfigCodec.RAIL_POSITIONS.toList(), config.layout.railPosition) { v -> set { it.copy(layout = it.layout.copy(railPosition = v)) } }
            Text("Waveform style", style = hud.caption)
            SettingChoice(PlayerConfigCodec.WAVEFORM_STYLES.toList(), config.layout.waveformStyle) { v -> set { it.copy(layout = it.layout.copy(waveformStyle = v)) } }
            Text("Visible widgets", style = hud.caption)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerConfigCodec.WIDGETS.forEach { w ->
                    Pill(
                        text = w.replace('_', ' '),
                        active = w in config.layout.visibleWidgets,
                        onClick = {
                            set {
                                val next = if (w in it.layout.visibleWidgets) it.layout.visibleWidgets - w else it.layout.visibleWidgets + w
                                if (next.isEmpty()) it else it.copy(layout = it.layout.copy(visibleWidgets = next))
                            }
                        },
                    )
                }
            }
        }

        SettingsSection("Audio, Lockscreen & Battery") {
            val serviceActive by system.serviceActive.collectAsStateWithLifecycle()
            TelemetryBadge(
                text = if (serviceActive) "BACKGROUND SERVICE · ACTIVE" else "BACKGROUND SERVICE · STANDBY",
                tint = if (serviceActive) hud.accent else hud.dim,
                borderColor = if (serviceActive) hud.accent else hud.outline,
            )
            SettingToggle("Keep playing when minimized / swiped", config.behavior.backgroundPlayback) { v -> set { it.copy(behavior = it.behavior.copy(backgroundPlayback = v)) } }
            SettingToggle("Pause when headphones unplugged", config.behavior.pauseOnUnplug) { v -> set { it.copy(behavior = it.behavior.copy(pauseOnUnplug = v)) } }
            Text("Preferred YouTube audio codec", style = hud.caption)
            SettingChoice(PlayerConfigCodec.CODECS.toList(), config.behavior.preferredCodec) { v -> set { it.copy(behavior = it.behavior.copy(preferredCodec = v)) } }
            SettingToggle("Auto-recall EQ per device", config.behavior.autoRecallDeviceEq) { v -> set { it.copy(behavior = it.behavior.copy(autoRecallDeviceEq = v)) } }
            SettingToggle("Expanded OLED lockscreen player", config.lockscreen.expandedOledEnabled) { v -> set { it.copy(lockscreen = it.lockscreen.copy(expandedOledEnabled = v)) } }
            SettingToggle("Show lyrics on OLED lockscreen", config.lockscreen.showLyrics) { v -> set { it.copy(lockscreen = it.lockscreen.copy(showLyrics = v)) } }
            SettingToggle("Anti-burn-in pixel shift", config.lockscreen.oledBurnInShift) { v -> set { it.copy(lockscreen = it.lockscreen.copy(oledBurnInShift = v)) } }
            SettingToggle("Live FFT only when EQ tab open", config.behavior.enableSpectrumWhenEqOpen) { v -> set { it.copy(behavior = it.behavior.copy(enableSpectrumWhenEqOpen = v)) } }
            Pill(
                text = "Allow Unrestricted Battery (Background)",
                onClick = {
                    runCatching {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ConfigJsonEditor(system = system, config = config)
        AudioAuditCard(system = system)
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    val hud = LocalHud.current
    Column(Modifier.fillMaxWidth().panel().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title.uppercase(), style = hud.caption)
        content()
    }
}

@Composable
private fun SettingRange(name: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val hud = LocalHud.current
    var shown by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row {
            Text(name, Modifier.weight(1f), style = hud.body)
            Text("%.2f".format(Locale.US, shown), style = hud.number, color = hud.dim)
        }
        Slider(
            value = shown,
            onValueChange = { shown = it },
            valueRange = range,
            onValueChangeFinished = { onChange(shown) },
            colors = SliderDefaults.colors(thumbColor = hud.text, activeTrackColor = hud.accent, inactiveTrackColor = hud.outline),
        )
    }
}

@Composable
private fun SettingToggle(name: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val hud = LocalHud.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), style = hud.body)
        Switch(
            checked = value,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = hud.onAccent,
                checkedTrackColor = hud.accent,
                uncheckedThumbColor = hud.dim,
                uncheckedTrackColor = hud.surface,
                uncheckedBorderColor = hud.focus,
            ),
        )
    }
}

@Composable
private fun SettingChoice(options: List<String>, value: String, onChange: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { opt -> Pill(opt, { onChange(opt) }, active = opt == value) }
    }
}

@UnstableApi
@Composable
private fun ConfigJsonEditor(system: YeaHearSystem, config: PlayerConfig) {
    val hud = LocalHud.current
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var text by remember(config) { mutableStateOf(system.configJson()) }
    var notes by remember { mutableStateOf<List<String>>(emptyList()) }

    fun apply(raw: String) {
        val result = system.applyConfigJson(raw)
        notes = result.errors + result.warnings.ifEmpty { if (result.isValid) listOf("Applied") else emptyList() }
        text = if (result.isValid) system.configJson() else raw
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() } }
            }
            raw.fold(::apply) { notes = listOf("This file could not be read") }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val done = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(system.configJson()) } }
            }
            notes = listOf(if (done.isSuccess) "Exported" else "This file could not be written")
        }
    }

    SettingsSection("ui_config.json") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Apply", { apply(text) }, active = true)
            Pill("Copy", { scope.launch { clipboard.setClipEntry(ClipData.newPlainText("ui_config", text).toClipEntry()) } })
            Pill("Import", { importLauncher.launch(arrayOf("*/*")) })
            Pill("Export", { exportLauncher.launch("ui_config.json") })
            Pill("Reset", { system.resetConfig(); notes = listOf("Reset to defaults") })
        }
        notes.forEach { Text(it, style = hud.label, color = hud.warning) }
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .background(hud.background)
                .border(hud.line, hud.outline)
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            textStyle = hud.number.merge(TextStyle(color = hud.text)),
            cursorBrush = SolidColor(hud.accent),
        )
    }
}

@UnstableApi
@Composable
private fun AudioAuditCard(system: YeaHearSystem) {
    val hud = LocalHud.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val json by produceState("") { value = withContext(Dispatchers.Default) { system.diagnosticsJson() } }

    SettingsSection("This Phone (Audio Audit)") {
        Text("yea-hear 0.1 · PolyForm Noncommercial 1.0.0", style = hud.label, color = hud.dim)
        Pill(
            text = "Copy full audio audit",
            active = true,
            onClick = { scope.launch { clipboard.setClipEntry(ClipData.newPlainText("yea-hear audit", json).toClipEntry()) } },
        )
    }
}
