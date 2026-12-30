package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.config.LayoutConfig
import io.github.yada912.yeahear.core.config.PlayerConfig
import io.github.yada912.yeahear.core.config.PlayerConfigCodec
import io.github.yada912.yeahear.core.config.ThemeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerConfigTest {
    @Test
    fun defaultConfigRoundTripsCleanly() {
        val original = PlayerConfig()
        assertTrue(original.lockscreen.showLyrics)
        assertTrue(original.behavior.backgroundPlayback)
        val encoded = PlayerConfigCodec.encode(original)
        val result = PlayerConfigCodec.decode(encoded)
        assertTrue(result.isValid)
        assertTrue(result.warnings.isEmpty())
        assertEquals(original, result.config)
    }

    @Test
    fun invalidFieldsAreAllReportedAtOnce() {
        val bad = PlayerConfig(
            theme = ThemeConfig(background = "black", accent = "#12345"),
            layout = LayoutConfig(density = "ultra-busy", railPosition = "bottom", visibleWidgets = emptyList()),
        )
        val result = PlayerConfigCodec.validate(bad)
        assertFalse(result.isValid)
        assertNull(result.config)
        assertTrue(result.errors.size >= 5)
    }

    @Test
    fun unknownWidgetsWarnAndAreNormalizedOut() {
        val withUnknown = PlayerConfig(
            layout = LayoutConfig(
                railControls = listOf("loop", "mystery", "loop"),
                visibleWidgets = listOf("album_art", "unknown_widget", "album_art"),
            ),
        )
        val result = PlayerConfigCodec.validate(withUnknown)
        assertTrue(result.isValid)
        assertNotNull(result.config)
        assertEquals(2, result.warnings.size)
        assertEquals(listOf("loop"), result.config?.layout?.railControls)
        assertEquals(listOf("album_art"), result.config?.layout?.visibleWidgets)
    }

    @Test
    fun invalidJsonFailsGracefully() {
        val result = PlayerConfigCodec.decode("{ not valid json")
        assertFalse(result.isValid)
        assertNull(result.config)
        assertTrue(result.errors.single().startsWith("JSON error:"))
    }
}
