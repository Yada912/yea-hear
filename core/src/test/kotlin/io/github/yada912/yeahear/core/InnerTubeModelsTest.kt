package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.youtube.InnerTubeModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InnerTubeModelsTest {
    @Test
    fun extractsVideoIdsFromAllCommonUrls() {
        assertEquals("dQw4w9WgXcQ", InnerTubeModels.extractVideoId("dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", InnerTubeModels.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RD"))
        assertEquals("dQw4w9WgXcQ", InnerTubeModels.extractVideoId("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", InnerTubeModels.extractVideoId("https://youtu.be/dQw4w9WgXcQ?t=30"))
        assertEquals("dQw4w9WgXcQ", InnerTubeModels.extractVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertNull(InnerTubeModels.extractVideoId("lofi hip hop mix"))
    }

    @Test
    fun parsesSearchVideoRenderers() {
        val sample = """
            {
              "contents": {
                "sectionListRenderer": {
                  "contents": [
                    {
                      "videoRenderer": {
                        "videoId": "abcDEF12345",
                        "title": { "runs": [ { "text": "Midnight Audio" } ] },
                        "ownerText": { "runs": [ { "text": "Synth Lab" } ] },
                        "lengthText": { "simpleText": "3:42" },
                        "thumbnail": { "thumbnails": [ { "url": "https://img.example/1.jpg" } ] }
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()
        val results = InnerTubeModels.parseSearchResponse(sample)
        assertEquals(1, results.size)
        assertEquals("abcDEF12345", results[0].videoId)
        assertEquals("Midnight Audio", results[0].title)
        assertEquals("Synth Lab", results[0].artist)
        assertEquals(222_000L, results[0].durationMs)
    }

    @Test
    fun selectsAudioOnlyOpusOverVideoAndDetectsExpiry() {
        val sample = """
            {
              "videoDetails": {
                "videoId": "abcDEF12345",
                "title": "Test Song",
                "author": "Test Artist",
                "lengthSeconds": "200"
              },
              "streamingData": {
                "adaptiveFormats": [
                  {
                    "mimeType": "video/mp4; codecs=\"avc1.640028\"",
                    "averageBitrate": 3000000,
                    "url": "https://example.com/video?expire=1700000500"
                  },
                  {
                    "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"",
                    "averageBitrate": 129000,
                    "audioSampleRate": "44100",
                    "url": "https://example.com/aac?expire=1700000500"
                  },
                  {
                    "mimeType": "audio/webm; codecs=\"opus\"",
                    "averageBitrate": 160000,
                    "audioSampleRate": "48000",
                    "url": "https://example.com/opus?expire=1700000500"
                  }
                ]
              }
            }
        """.trimIndent()

        val opus = InnerTubeModels.parsePlayerAudioStream(sample, preferredCodec = "opus")
        assertNotNull(opus)
        assertEquals("OPUS", opus!!.codec)
        assertEquals(160, opus.bitrateKbps)
        assertEquals(1700000500L, opus.expiresAtEpochSec)

        val aac = InnerTubeModels.parsePlayerAudioStream(sample, preferredCodec = "aac")
        assertEquals("AAC", aac!!.codec)

        assertFalse(InnerTubeModels.needsStreamRefresh(1700000500L, 1700000000L, marginSec = 300L))
        assertTrue(InnerTubeModels.needsStreamRefresh(1700000500L, 1700000250L, marginSec = 300L))
    }

    @Test
    fun parsesPlayabilityErrorsAndReturnsNullOnOk() {
        val ok = """{"playabilityStatus":{"status":"OK"}}"""
        assertNull(InnerTubeModels.parsePlayabilityError(ok))

        val bot = """{"playabilityStatus":{"status":"LOGIN_REQUIRED","reason":"Sign in to confirm you're not a bot"}}"""
        assertEquals("LOGIN_REQUIRED: Sign in to confirm you're not a bot", InnerTubeModels.parsePlayabilityError(bot))

        val unplayable = """{"playabilityStatus":{"status":"UNPLAYABLE"}}"""
        assertEquals("UNPLAYABLE", InnerTubeModels.parsePlayabilityError(unplayable))
    }
}
