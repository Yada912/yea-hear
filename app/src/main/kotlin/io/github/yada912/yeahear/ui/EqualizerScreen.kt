package io.github.yada912.yeahear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.core.audio.EqChannel
import io.github.yada912.yeahear.core.audio.LightweightSpectrum
import io.github.yada912.yeahear.core.audio.StereoEqChain
import io.github.yada912.yeahear.core.audio.StereoEqProfile
import io.github.yada912.yeahear.engine.YeaHearSystem
import java.util.Locale
import kotlin.math.abs

@UnstableApi
@Composable
fun EqualizerScreen(system: YeaHearSystem, modifier: Modifier = Modifier) {
    val hud = LocalHud.current
    val route by system.outputs.collectAsStateWithLifecycle()
    val profile by system.activeProfile.collectAsStateWithLifecycle()
    val spectrum by system.spectrum.collectAsStateWithLifecycle()
    val eq = profile.eq

    var editChannel by remember { mutableStateOf(EqChannel.LEFT) }
    var newSlotName by remember { mutableStateOf("") }
    var addingSlot by remember { mutableStateOf(false) }

    // Enable live FFT only while this screen is visible (zero background CPU).
    DisposableEffect(Unit) {
        system.setSpectrumEnabled(true)
        onDispose { system.setSpectrumEnabled(false) }
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Active Output & Per-Device Profile Card
        Column(Modifier.fillMaxWidth().panel().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HudIcon(outputIconName(route.active.kind), hud.accent, size = 18.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(route.active.displayName, style = hud.title)
                    Text("${route.active.kind.label} · ${route.active.key}", style = hud.caption)
                }
                Text(
                    if (StereoEqChain.isBypass(eq)) "BYPASS" else "ACTIVE",
                    style = hud.number,
                    color = if (StereoEqChain.isBypass(eq)) hud.dim else hud.accent,
                )
            }

            // Detected outputs strip
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                route.available.forEach { out ->
                    TelemetryBadge(
                        text = out.displayName,
                        tint = if (out.active) hud.accent else hud.dim,
                        borderColor = if (out.active) hud.accent else hud.outline,
                    )
                }
            }

            // Named analog IEM slots for the current device key
            Text("PROFILE SLOTS (E.G. MULTIPLE 3.5MM IEMS)", style = hud.caption)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                profile.slots.keys.forEach { slot ->
                    Pill(
                        text = slot,
                        active = slot == profile.activeSlot,
                        onClick = { system.selectDeviceSlot(slot) },
                    )
                }
                Pill(
                    text = "New",
                    icon = "plus",
                    onClick = { addingSlot = !addingSlot },
                )
            }
            if (addingSlot) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = newSlotName,
                        onValueChange = { newSlotName = it },
                        singleLine = true,
                        textStyle = hud.body.copy(color = hud.text),
                        cursorBrush = SolidColor(hud.accent),
                        modifier = Modifier
                            .weight(1f)
                            .panel(color = hud.background)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    )
                    Pill("Save", active = true, onClick = {
                        if (newSlotName.isNotBlank()) {
                            system.selectDeviceSlot(newSlotName)
                            newSlotName = ""
                            addingSlot = false
                        }
                    })
                }
            }
        }

        // Link / Unlink L/R Toggle & Active Channel Picker
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pill(
                text = if (eq.linked) "L/R Linked" else "L/R Independent",
                icon = if (eq.linked) "link" else "unlink",
                active = !eq.linked,
                onClick = { system.setEqLinked(!eq.linked) },
            )
            if (!eq.linked) {
                Pill("Left", active = editChannel == EqChannel.LEFT, onClick = { editChannel = EqChannel.LEFT })
                Pill("Right", active = editChannel == EqChannel.RIGHT, onClick = { editChannel = EqChannel.RIGHT })
            }
            Spacer(Modifier.weight(1f))
            Pill("Flat", onClick = { system.selectPreset(StereoEqChain.PRESETS.first()) })
        }

        // Interactive Dual-Curve 10-Band EQ Graph
        val targetChannel = if (eq.linked) EqChannel.BOTH else editChannel
        DualCurveEqCanvas(
            eq = eq,
            editChannel = targetChannel,
            spectrumBars = spectrum,
            onBandChange = { idx, db -> system.setEqBand(targetChannel, idx, db) },
        )

        // Exact band values readout strip
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StereoEqChain.BANDS.forEachIndexed { i, hz ->
                val lDb = eq.leftBands.getOrElse(i) { 0f }
                val rDb = eq.rightBands.getOrElse(i) { 0f }
                Column(
                    Modifier.panel().padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(StereoEqChain.formatBandLabel(hz), style = hud.caption)
                    if (eq.linked) {
                        Text("${if (lDb >= 0f) "+" else ""}${"%.1f".format(Locale.US, lDb)}", style = hud.number, color = hud.text)
                    } else {
                        Text("L${if (lDb >= 0f) "+" else ""}${"%.0f".format(Locale.US, lDb)}", style = hud.number, color = hud.leftColor)
                        Text("R${if (rDb >= 0f) "+" else ""}${"%.0f".format(Locale.US, rDb)}", style = hud.number, color = hud.rightColor)
                    }
                }
            }
        }

        // Preset switcher
        Text("PRESETS", style = hud.caption)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StereoEqChain.PRESETS.forEach { preset ->
                Pill(
                    text = preset.presetName,
                    active = eq.presetName == preset.presetName,
                    onClick = { system.selectPreset(preset) },
                )
            }
        }

        // Preamp + True-Peak Limiter
        Column(Modifier.fillMaxWidth().panel().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Preamp Gain", Modifier.weight(1f), style = hud.body)
                Text("${if (eq.preampDb >= 0f) "+" else ""}${"%.1f".format(Locale.US, eq.preampDb)} dB", style = hud.number, color = hud.dim)
            }
            Slider(
                value = eq.preampDb,
                onValueChange = { system.setPreampDb(Math.round(it * 2f) / 2f) },
                valueRange = StereoEqChain.MIN_PREAMP_DB..StereoEqChain.MAX_PREAMP_DB,
                colors = SliderDefaults.colors(
                    thumbColor = hud.text,
                    activeTrackColor = hud.accent,
                    inactiveTrackColor = hud.outline,
                ),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Lookahead Peak Limiter (-0.5 dBFS)", Modifier.weight(1f), style = hud.body)
                Switch(
                    checked = eq.limiterEnabled,
                    onCheckedChange = system::setLimiterEnabled,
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

        // Balance control mirrors Now Playing
        BalanceSliderCard(balanceDb = eq.balanceDb, onBalanceChange = system::setBalanceDb)
    }
}

@Composable
private fun DualCurveEqCanvas(
    eq: StereoEqProfile,
    editChannel: EqChannel,
    spectrumBars: FloatArray?,
    onBandChange: (Int, Float) -> Unit,
) {
    val hud = LocalHud.current
    val latestOnChange by rememberUpdatedState(onBandChange)
    val bandCount = StereoEqChain.BANDS.size

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .panel(color = hud.background)
            .pointerInput(editChannel) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val padX = 20.dp.toPx()
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val band = (0 until bandCount).minBy { idx ->
                        val bx = padX + usableW * idx / (bandCount - 1)
                        abs(bx - down.position.x)
                    }
                    fun updateAt(y: Float) {
                        val norm = (0.5f - y / size.height) * 2f
                        val rawDb = (norm * StereoEqChain.MAX_DB).coerceIn(StereoEqChain.MIN_DB, StereoEqChain.MAX_DB)
                        val snapped = Math.round(rawDb * 2f) / 2f
                        latestOnChange(band, if (abs(snapped) < 0.4f) 0f else snapped)
                    }
                    down.consume()
                    updateAt(down.position.y)
                    drag(down.id) { change ->
                        change.consume()
                        updateAt(change.position.y)
                    }
                }
            },
    ) {
        val padX = 20.dp.toPx()
        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
        val midY = size.height / 2f

        // Live spectrum bars behind curve when EQ screen is open
        spectrumBars?.let { bars ->
            val barW = size.width / LightweightSpectrum.BAR_COUNT
            bars.forEachIndexed { i, db ->
                val norm = ((db - LightweightSpectrum.FLOOR_DB) / abs(LightweightSpectrum.FLOOR_DB)).coerceIn(0f, 1f)
                val barH = norm * size.height * 0.92f
                drawRect(
                    color = hud.focus.copy(alpha = 0.22f),
                    topLeft = Offset(i * barW + 1f, size.height - barH),
                    size = Size((barW - 2f).coerceAtLeast(1f), barH),
                )
            }
        }

        // Grid lines at -6, 0, +6 dB
        listOf(-6f, 0f, 6f).forEach { db ->
            val y = midY - (db / StereoEqChain.MAX_DB) * (size.height * 0.44f)
            drawLine(
                color = if (db == 0f) hud.focus.copy(alpha = 0.6f) else hud.outline.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        fun drawCurve(bands: List<Float>, color: Color, showHandles: Boolean) {
            val pts = (0 until bandCount).map { i ->
                val x = padX + usableW * i / (bandCount - 1)
                val db = bands.getOrElse(i) { 0f }.coerceIn(StereoEqChain.MIN_DB, StereoEqChain.MAX_DB)
                val y = midY - (db / StereoEqChain.MAX_DB) * (size.height * 0.44f)
                Offset(x, y)
            }
            val path = Path().apply {
                moveTo(0f, pts.first().y)
                pts.forEachIndexed { idx, p ->
                    if (idx == 0) lineTo(p.x, p.y)
                    else {
                        val prev = pts[idx - 1]
                        val cx = (prev.x + p.x) / 2f
                        cubicTo(cx, prev.y, cx, p.y, p.x, p.y)
                    }
                }
                lineTo(size.width, pts.last().y)
            }
            drawPath(path, color = color, style = Stroke(width = 2.dp.toPx()))
            if (showHandles) {
                pts.forEach { p ->
                    drawCircle(hud.background, 5.5.dp.toPx(), p)
                    drawCircle(color, 5.5.dp.toPx(), p, style = Stroke(width = 2.dp.toPx()))
                }
            }
        }

        if (eq.linked) {
            drawCurve(eq.leftBands, hud.accent, showHandles = true)
        } else {
            drawCurve(eq.leftBands, hud.leftColor, showHandles = editChannel == EqChannel.LEFT)
            drawCurve(eq.rightBands, hud.rightColor, showHandles = editChannel == EqChannel.RIGHT)
        }
    }
}
