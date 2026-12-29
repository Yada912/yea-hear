package io.github.yada912.yeahear.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.yada912.yeahear.core.config.PlayerConfig

/**
 * Every visual token comes from ui_config.json. Nothing in the UI screens should hardcode colors
 * or radii — matching de-cam's Hud contract with RonDesignLab anti-halation & tonal elevation.
 */
@Immutable
class Hud(val config: PlayerConfig) {
    val background = color(config.theme.background)
    val surface = color(config.theme.surface)
    val surfaceElevated = color(config.theme.surfaceElevated)
    val outline = color(config.theme.outline)
    val focus = color(config.theme.outlineFocus)
    val text = color(config.theme.textPrimary)
    val dim = color(config.theme.textSecondary)
    val accent = color(config.theme.accent)
    val onAccent = if (accent.luminance() > 0.45f) Color.Black else Color.White
    val leftColor = color(config.theme.leftChannel)
    val rightColor = color(config.theme.rightChannel)
    val warning = color(config.theme.warning)
    val error = color(config.theme.error)

    val radius: Dp = config.geometry.cornerRadiusDp.dp
    val artworkRadius: Dp = config.geometry.artworkCornerRadiusDp.dp
    val line: Dp = config.geometry.outlineWidthDp.dp
    val pad: Dp = config.geometry.controlPaddingDp.dp
    val target: Dp = (44f * config.geometry.buttonScale).coerceAtLeast(44f).dp

    private val textScale = config.typography.textScale
    val label = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * textScale).sp,
        color = text,
    )
    val body = label.copy(
        fontWeight = FontWeight.Normal,
        fontSize = (14f * textScale).sp,
        lineHeight = (20f * textScale).sp,
    )
    val title = label.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = (18f * textScale).sp,
    )
    val headline = label.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = (22f * textScale).sp,
        letterSpacing = (-0.3).sp,
    )
    val caption = label.copy(
        fontSize = (10f * textScale).sp,
        letterSpacing = 0.5.sp,
        color = dim,
    )
    val number = label.copy(
        fontFamily = if (config.typography.monoTelemetry) FontFamily.Monospace else FontFamily.SansSerif,
        fontFeatureSettings = "tnum",
        fontSize = (12f * textScale * config.typography.monoScale).sp,
    )

    companion object {
        fun color(hex: String): Color {
            val v = hex.removePrefix("#")
            return Color(if (v.length == 6) 0xFF000000L or v.toLong(16) else v.toLong(16))
        }
    }
}

val LocalHud = staticCompositionLocalOf { Hud(PlayerConfig()) }

@Composable
fun YeaHearTheme(config: PlayerConfig, content: @Composable () -> Unit) {
    val hud = remember(config) { Hud(config) }
    CompositionLocalProvider(LocalHud provides hud) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = hud.accent,
                onPrimary = hud.onAccent,
                background = hud.background,
                onBackground = hud.text,
                surface = hud.surface,
                onSurface = hud.text,
                surfaceVariant = hud.surfaceElevated,
                outline = hud.outline,
                error = hud.error,
                surfaceTint = Color.Transparent,
            ),
            content = content,
        )
    }
}
