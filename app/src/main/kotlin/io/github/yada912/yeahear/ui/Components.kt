package io.github.yada912.yeahear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.yada912.yeahear.core.device.OutputKind

/** Inline single-stroke 24x24 icon registry (zero icon-pack bloat, stroke driven by ui_config.json). */
private val ICONS = mapOf(
    "play" to "M7,4.5 L19,12 L7,19.5 Z",
    "pause" to "M8,5 V19 M16,5 V19",
    "next" to "M6,5 L15,12 L6,19 Z M18,5 V19",
    "prev" to "M18,5 L9,12 L18,19 Z M6,5 V19",
    "loop" to "M4,12 V9 a3,3 0 0,1 3,-3 H19 M16,3 L19,6 L16,9 M20,12 V15 a3,3 0 0,1 -3,3 H5 M8,21 L5,18 L8,15",
    "repeat_one" to "M4,12 V9 a3,3 0 0,1 3,-3 H19 M16,3 L19,6 L16,9 M20,12 V15 a3,3 0 0,1 -3,3 H5 M8,21 L5,18 L8,15 M11,10.5 L12.5,9.5 V14.5",
    "shuffle" to "M4,7 H8 L16,17 H20 M17,14 L20,17 L17,20 M4,17 H8 L11,13.5 M14,10 L16,7 H20 M17,4 L20,7 L17,10",
    "eq" to "M6,5 V19 M12,5 V19 M18,5 V19 M4,9 H8 M10,15 H14 M16,10 H20",
    "link" to "M9,15 L15,9 M10,7 L12,5 a4,4 0 0,1 5.6,5.6 L15.6,12.6 M14,17 L12,19 a4,4 0 0,1 -5.6,-5.6 L8.4,11.4",
    "unlink" to "M9,15 L11,13 M13,11 L15,9 M10,7 L12,5 a4,4 0 0,1 5.6,5.6 L15.6,12.6 M14,17 L12,19 a4,4 0 0,1 -5.6,-5.6 L8.4,11.4 M4,4 L7,7 M17,17 L20,20",
    "wired" to "M6,13 V11 a6,6 0 0,1 12,0 V13 M6,13 H8 V18 H6 Z M16,13 H18 V18 H16 Z",
    "usb" to "M12,4 V18 M12,4 L9.5,7 H14.5 Z M12,13 L8,10 V8 M12,15 L16,12 V10 M10,19 H14",
    "bluetooth" to "M7,8 L17,16 L12,20 V4 L17,8 L7,16",
    "speaker" to "M5,9 H9 L14,5 V19 L9,15 H5 Z M17.5,9 a4.5,4.5 0 0,1 0,6 M19.8,6.5 a8,8 0 0,1 0,11",
    "wifi" to "M3,9 a13,13 0 0,1 18,0 M6.5,12.5 a8,8 0 0,1 11,0 M10,16 a3,3 0 0,1 4,0 M12,19 h0.01",
    "search" to "M10.5,10.5 m-6.5,0 a6.5,6.5 0 1,0 13,0 a6.5,6.5 0 1,0 -13,0 M15.5,15.5 L20,20",
    "queue" to "M4,7 H16 M4,12 H16 M4,17 H12 M18,14 V20 M15,17 H21",
    "lock" to "M6,11 H18 V20 H6 Z M8.5,11 V8 a3.5,3.5 0 0,1 7,0 V11",
    "gear" to "M4,7 H13 M17,7 H20 M4,17 H7 M11,17 H20 M15,5 a2,2 0 1,0 0.01,0 Z M9,15 a2,2 0 1,0 0.01,0 Z",
    "close" to "M6,6 L18,18 M18,6 L6,18",
    "plus" to "M12,5 V19 M5,12 H19",
    "minus" to "M5,12 H19",
    "trash" to "M5,7 H19 M9.5,7 V4.5 H14.5 V7 M7,7 L8,20 H16 L17,7",
    "up" to "M6,15 L12,9 L18,15",
    "down" to "M6,9 L12,15 L18,9",
    "volume" to "M5,9 H9 L14,5 V19 L9,15 H5 Z M17.5,9 a4.5,4.5 0 0,1 0,6",
    "refresh" to "M4,12 a8,8 0 0,1 13.7,-5.6 L20,8.5 M20,4 V8.5 H15.5 M20,12 a8,8 0 0,1 -13.7,5.6 L4,15.5",
    "tone" to "M3,12 Q6,5 9,12 T15,12 T21,12",
    "home" to "M4,11 L12,4 L20,11 V19.5 H14.5 V14 H9.5 V19.5 H4 Z",
    "compass" to "M12,3 a9,9 0 1,0 0.01,0 Z M15.5,8.5 L13.2,13.2 L8.5,15.5 L10.8,10.8 Z",
    "library" to "M5,5 V19 M9.5,5 V19 M14,5 L19,19",
    "thumb_up" to "M7,11 V20 H4 V11 Z M7,11 L11,4 a2,2 0 0,1 2,2 V10 H18.5 a2,2 0 0,1 2,2.4 L19.2,18.4 a2,2 0 0,1 -2,1.6 H7",
    "thumb_down" to "M7,13 V4 H4 V13 Z M7,13 L11,20 a2,2 0 0,0 2,-2 V14 H18.5 a2,2 0 0,0 2,-2.4 L19.2,5.6 a2,2 0 0,0 -2,-1.6 H7",
    "lyrics" to "M5,6 H19 M5,10.5 H15 M5,15 H19 M5,19 H12",
    "playlist_add" to "M4,7 H15 M4,12 H15 M4,17 H10 M17.5,13 V20 M14,16.5 H21",
    "user" to "M12,4 a4,4 0 1,0 0.01,0 Z M5,20 a7,6 0 0,1 14,0",
    "back" to "M15,5 L8,12 L15,19",
    "radio" to "M12,12 m-2,0 a2,2 0 1,0 4,0 a2,2 0 1,0 -4,0 M7.5,7.5 a6.4,6.4 0 0,0 0,9 M16.5,7.5 a6.4,6.4 0 0,1 0,9 M4.5,4.5 a10.6,10.6 0 0,0 0,15 M19.5,4.5 a10.6,10.6 0 0,1 0,15",
)

fun outputIconName(kind: OutputKind): String = when (kind) {
    OutputKind.USB_DAC -> "usb"
    OutputKind.WIRED_HEADPHONES, OutputKind.WIRED_HEADSET, OutputKind.WIRED_LINE_OUT -> "wired"
    OutputKind.BLUETOOTH_A2DP, OutputKind.BLUETOOTH_LE -> "bluetooth"
    OutputKind.WIFI_SYNC -> "wifi"
    OutputKind.SPEAKER -> "speaker"
}

@Composable
fun HudIcon(name: String, tint: Color, size: Dp = 20.dp, description: String? = null) {
    val g = LocalHud.current.config.geometry
    val image = remember(name, g.iconStrokeDp) {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            addPathNodes(ICONS[name] ?: ICONS.getValue("gear")),
            stroke = SolidColor(Color.White),
            strokeLineWidth = g.iconStrokeDp,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
    }
    Icon(image, description, Modifier.size(size * g.iconScale), tint)
}

@Composable
fun Modifier.panel(
    color: Color? = null,
    border: Color? = null,
    elevated: Boolean = false,
    radiusOverride: Dp? = null,
): Modifier {
    val hud = LocalHud.current
    val shape = RoundedCornerShape(radiusOverride ?: hud.radius)
    val bg = color ?: if (elevated) hud.surfaceElevated else hud.surface
    return clip(shape).background(bg).border(hud.line, border ?: hud.outline, shape)
}

@Composable
fun Pill(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    active: Boolean = false,
    accentFill: Boolean = false,
    enabled: Boolean = true,
    description: String? = text,
) {
    val hud = LocalHud.current
    val labels = hud.config.typography.labels
    val bg = when {
        accentFill && active -> hud.accent
        active -> hud.surfaceElevated
        else -> hud.surface
    }
    val border = if (active) hud.accent else hud.outline
    val fg = when {
        accentFill && active -> hud.onAccent
        active -> hud.accent
        else -> hud.text
    }

    Row(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = hud.target)
            .widthIn(min = hud.target)
            .panel(color = bg, border = border)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = hud.pad),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val showIcon = icon != null && (labels != "text-only" || text == null)
        if (showIcon) HudIcon(icon, fg, size = 18.dp, description = description)
        if (text != null && (labels != "icon-only" || !showIcon)) {
            if (showIcon) Spacer(Modifier.width(6.dp))
            Text(text, style = hud.label, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun IconRailButton(
    icon: String,
    active: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val hud = LocalHud.current
    Box(
        Modifier
            .size(hud.target)
            .panel(
                color = if (active) hud.surfaceElevated else hud.surface,
                border = if (active) hud.accent else hud.outline,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        HudIcon(icon, if (active) hud.accent else hud.dim, size = 19.dp, description = description)
    }
}

@Composable
fun TelemetryBadge(
    text: String,
    tint: Color? = null,
    borderColor: Color? = null,
) {
    val hud = LocalHud.current
    Box(
        Modifier
            .panel(color = hud.surface, border = borderColor ?: hud.outline, radiusOverride = 6.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, style = hud.number, color = tint ?: hud.dim, maxLines = 1)
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(java.util.Locale.US, mins, secs)
}
