package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.lyrics.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsEngineTest {
    @Test
    fun parsesLrcTimestampsOffsetsAndMultiTagLines() {
        val lrc = """
            [offset:500]
            [00:10.50]First line
            [00:20.00][01:05.250]Chorus line
            [00:15.00]Second line
        """.trimIndent()
        val doc = LrcParser.parseLrc(lrc, trackId = "t1")
        assertTrue(doc.isSynced)
        assertEquals(4, doc.lines.size)
        assertEquals(10_000L, doc.lines[0].timeMs)
        assertEquals("First line", doc.lines[0].text)
        assertEquals(14_500L, doc.lines[1].timeMs)
        assertEquals("Second line", doc.lines[1].text)
        assertEquals(19_500L, doc.lines[2].timeMs)
        assertEquals(64_750L, doc.lines[3].timeMs)

        assertEquals(-1, LrcParser.activeLineIndex(doc.lines, 5_000L))
        assertEquals(0, LrcParser.activeLineIndex(doc.lines, 10_000L))
        assertEquals(1, LrcParser.activeLineIndex(doc.lines, 17_000L))
        assertEquals(3, LrcParser.activeLineIndex(doc.lines, 90_000L))
    }

    @Test
    fun cleansYoutubeTitleNoise() {
        assertEquals(
            "RX-0",
            LrcParser.cleanTrackTitle("RX-0 (Official Music Video) | Mobile Suit Gundam Unicorn"),
        )
        assertEquals(
            "Midnight City",
            LrcParser.cleanTrackTitle("Midnight City [Official Audio] feat. Someone"),
        )
    }

    @Test
    fun prefersSyncedRecordClosestInDurationFromLrclibArray() {
        val response = """
            [
              { "id": 1, "duration": 200.0, "plainLyrics": "Only plain text\nLine 2", "syncedLyrics": null },
              { "id": 2, "duration": 260.0, "plainLyrics": "Plain", "syncedLyrics": "[00:05.00]Far match" },
              { "id": 3, "duration": 202.0, "plainLyrics": "Plain", "syncedLyrics": "[00:05.00]Best match" }
            ]
        """.trimIndent()
        val doc = LrcParser.parseLrclibResponse(response, trackId = "t2", targetDurationSec = 201L)
        assertNotNull(doc)
        assertTrue(doc!!.isSynced)
        assertEquals("Best match", doc.lines.single().text)

        val instrumental = """{ "id": 9, "instrumental": true, "plainLyrics": null, "syncedLyrics": null }"""
        val instDoc = LrcParser.parseLrclibResponse(instrumental, trackId = "t3")
        assertNotNull(instDoc)
        assertFalse(instDoc!!.isSynced)
        assertTrue(instDoc.isInstrumental)
    }
}
