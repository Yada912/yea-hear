package io.github.yada912.yeahear.core.config

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Modular JSON-editable UI configuration (ui_config.json).
 * Shares the same top-level conventions as de-cam's hud_config.json so one design language
 * travels cleanly between projects, while layering RonDesignLab anti-halation & tonal elevation tokens.
 */
@Serializable
data class PlayerConfig(
    val version: String = PlayerConfigCodec.VERSION,
    val theme: ThemeConfig = ThemeConfig(),
    val typography: TypographyConfig = TypographyConfig(),
    val geometry: GeometryConfig = GeometryConfig(),
    val layout: LayoutConfig = LayoutConfig(),
    val lockscreen: LockscreenConfig = LockscreenConfig(),
    val behavior: BehaviorConfig = BehaviorConfig(),
)

@Serializable
data class ThemeConfig(
    /** True black OLED canvas to minimize pixel power draw. */
    val background: String = "#000000",
    /** Primary tonal card surface. */
    val surface: String = "#111111",
    /** Elevated floating surface (bottom bar, modal cards, active pills). */
    val surfaceElevated: String = "#1A1A1E",
    val outline: String = "#333333",
    val outlineFocus: String = "#888888",
    /** Slightly softened off-white to avoid OLED halation/blooming during long sessions. */
    val textPrimary: String = "#F2F2F5",
    val textSecondary: String = "#8E8E93",
    /** Purposeful studio accent used for active transport, EQ curve, and live sync status. */
    val accent: String = "#00E676",
    /** Left-channel visual identity when L/R EQ curves are unlinked. */
    val leftChannel: String = "#64D2FF",
    /** Right-channel visual identity when L/R EQ curves are unlinked. */
    val rightChannel: String = "#FF9F0A",
    val warning: String = "#FFB300",
    val error: String = "#FF453A",
)

@Serializable
data class TypographyConfig(
    val sansFont: String = "Inter",
    val monoFont: String = "JetBrains Mono",
    val textScale: Float = 1f,
    val monoScale: Float = 1f,
    val monoTelemetry: Boolean = true,
    val labels: String = "icon+text",
)

@Serializable
data class GeometryConfig(
    val buttonScale: Float = 1f,
    val cornerRadiusDp: Float = 12f,
    val artworkCornerRadiusDp: Float = 16f,
    val outlineWidthDp: Float = 1f,
    val controlPaddingDp: Float = 10f,
    val iconStrokeDp: Float = 1.75f,
    val iconScale: Float = 1f,
)

@Serializable
data class LayoutConfig(
    /** minimal | balanced | studio */
    val density: String = "balanced",
    /** left | right | hidden */
    val railPosition: String = "left",
    val railControls: List<String> = listOf("loop", "shuffle", "repeat_one"),
    val visibleWidgets: List<String> = listOf(
        "telemetry_badges",
        "album_art",
        "waveform",
        "transport",
        "balance_slider",
        "output_pill",
        "sync_strip",
    ),
    val artworkScale: Float = 1f,
    /** bars | line | minimal */
    val waveformStyle: String = "bars",
)

@Serializable
data class LockscreenConfig(
    val expandedOledEnabled: Boolean = true,
    val showQuickEqPresets: Boolean = true,
    val showClock: Boolean = true,
    val showLyrics: Boolean = true,
    val oledBurnInShift: Boolean = true,
    val dimAlpha: Float = 0.85f,
)

@Serializable
data class BehaviorConfig(
    val haptics: Boolean = true,
    val autoRecallDeviceEq: Boolean = true,
    val backgroundPlayback: Boolean = true,
    val pauseOnUnplug: Boolean = true,
    /** opus | aac */
    val preferredCodec: String = "opus",
    val animationMs: Int = 120,
    val enableSpectrumWhenEqOpen: Boolean = true,
)

data class ConfigValidation(
    val config: PlayerConfig?,
    val errors: List<String>,
    val warnings: List<String>,
) {
    val isValid: Boolean get() = errors.isEmpty()
}

object PlayerConfigCodec {
    const val VERSION = "1.0"

    val DENSITIES = setOf("minimal", "balanced", "studio")
    val RAIL_POSITIONS = setOf("left", "right", "hidden")
    val RAIL_CONTROLS = setOf("loop", "shuffle", "repeat_one")
    val WIDGETS = setOf(
        "telemetry_badges",
        "album_art",
        "waveform",
        "transport",
        "balance_slider",
        "output_pill",
        "sync_strip",
    )
    val WAVEFORM_STYLES = setOf("bars", "line", "minimal")
    val LABELS = setOf("icon-only", "text-only", "icon+text")
    val CODECS = setOf("opus", "aac")

    private val HEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(config: PlayerConfig): String = json.encodeToString(config)

    fun decode(raw: String): ConfigValidation {
        val parsed = runCatching { json.decodeFromString<PlayerConfig>(raw) }.getOrElse {
            return ConfigValidation(
                config = null,
                errors = listOf("JSON error: ${it.message?.lineSequence()?.firstOrNull() ?: "invalid"}"),
                warnings = emptyList(),
            )
        }
        return validate(parsed)
    }

    /** Collects every error and warning in one pass so hand-edited configs are easy to fix. */
    fun validate(config: PlayerConfig): ConfigValidation {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        fun color(path: String, value: String) {
            if (!HEX.matches(value)) errors += "$path must be #RRGGBB or #AARRGGBB (got '$value')"
        }

        fun range(path: String, value: Float, min: Float, max: Float) {
            if (value.isNaN() || value < min || value > max) {
                errors += "$path must be between $min and $max (got $value)"
            }
        }

        fun choice(path: String, value: String, allowed: Set<String>) {
            if (value !in allowed) errors += "$path must be one of $allowed (got '$value')"
        }

        with(config.theme) {
            color("theme.background", background)
            color("theme.surface", surface)
            color("theme.surfaceElevated", surfaceElevated)
            color("theme.outline", outline)
            color("theme.outlineFocus", outlineFocus)
            color("theme.textPrimary", textPrimary)
            color("theme.textSecondary", textSecondary)
            color("theme.accent", accent)
            color("theme.leftChannel", leftChannel)
            color("theme.rightChannel", rightChannel)
            color("theme.warning", warning)
            color("theme.error", error)
        }

        with(config.typography) {
            range("typography.textScale", textScale, 0.8f, 1.5f)
            range("typography.monoScale", monoScale, 0.8f, 1.5f)
            choice("typography.labels", labels, LABELS)
        }

        with(config.geometry) {
            range("geometry.buttonScale", buttonScale, 0.8f, 1.4f)
            range("geometry.cornerRadiusDp", cornerRadiusDp, 0f, 28f)
            range("geometry.artworkCornerRadiusDp", artworkCornerRadiusDp, 0f, 36f)
            range("geometry.outlineWidthDp", outlineWidthDp, 0.5f, 2.5f)
            range("geometry.controlPaddingDp", controlPaddingDp, 4f, 24f)
            range("geometry.iconStrokeDp", iconStrokeDp, 1f, 3f)
            range("geometry.iconScale", iconScale, 0.8f, 1.5f)
        }

        with(config.layout) {
            choice("layout.density", density, DENSITIES)
            choice("layout.railPosition", railPosition, RAIL_POSITIONS)
            choice("layout.waveformStyle", waveformStyle, WAVEFORM_STYLES)
            range("layout.artworkScale", artworkScale, 0.6f, 1.3f)
            (railControls.toSet() - RAIL_CONTROLS).forEach {
                warnings += "layout.railControls: '$it' is unknown and will be ignored"
            }
            (visibleWidgets.toSet() - WIDGETS).forEach {
                warnings += "layout.visibleWidgets: '$it' is unknown and will be ignored"
            }
            if (visibleWidgets.none { it in WIDGETS }) {
                errors += "layout.visibleWidgets needs at least one of $WIDGETS"
            }
        }

        with(config.lockscreen) {
            range("lockscreen.dimAlpha", dimAlpha, 0.3f, 1f)
        }

        with(config.behavior) {
            choice("behavior.preferredCodec", preferredCodec, CODECS)
            range("behavior.animationMs", animationMs.toFloat(), 0f, 300f)
        }

        return ConfigValidation(
            config = if (errors.isEmpty()) normalize(config) else null,
            errors = errors,
            warnings = warnings,
        )
    }

    private fun normalize(config: PlayerConfig): PlayerConfig = config.copy(
        layout = config.layout.copy(
            railControls = config.layout.railControls.filter { it in RAIL_CONTROLS }.distinct(),
            visibleWidgets = config.layout.visibleWidgets.filter { it in WIDGETS }.distinct(),
        ),
    )
}
