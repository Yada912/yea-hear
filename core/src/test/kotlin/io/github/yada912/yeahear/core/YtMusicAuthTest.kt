package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.youtube.YtMusicAuth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YtMusicAuthTest {
    @Test
    fun extractsSapisidPrefersSecure3Papisid() {
        val cookie = "SID=abc; SAPISID=legacy_123; __Secure-3PAPISID=secure_456; HSID=xyz"
        assertEquals("secure_456", YtMusicAuth.extractSapisid(cookie))
        assertTrue(YtMusicAuth.isValidSession(cookie))

        val legacyOnly = "SID=abc; SAPISID=legacy_123"
        assertEquals("legacy_123", YtMusicAuth.extractSapisid(legacyOnly))

        assertNull(YtMusicAuth.extractSapisid("PREF=f6=400; VISITOR_INFO1_LIVE=xyz"))
        assertFalse(YtMusicAuth.isValidSession("PREF=f6=400"))
    }

    @Test
    fun buildsDeterministicSapisidHashHeader() {
        val header = YtMusicAuth.buildSapisidHash(
            sapisid = "test_sapisid",
            origin = "https://music.youtube.com",
            nowSec = 1_700_000_000L,
        )
        assertTrue(header.startsWith("SAPISIDHASH 1700000000_"))
        val hash = header.substringAfter("_")
        assertEquals(40, hash.length)
        // Re-evaluating with same inputs yields the exact same digest.
        assertEquals(header, YtMusicAuth.buildSapisidHash("test_sapisid", "https://music.youtube.com", 1_700_000_000L))
    }

    @Test
    fun parsesAccountMenuHeader() {
        val json = """
            {
              "actions": [
                {
                  "openPopupAction": {
                    "popup": {
                      "multiPageMenuRenderer": {
                        "header": {
                          "activeAccountHeaderRenderer": {
                            "accountName": { "runs": [ { "text": "YANDE~" } ] },
                            "channelHandle": { "runs": [ { "text": "@yande" } ] },
                            "accountPhoto": {
                              "thumbnails": [ { "url": "https://yt3.example/avatar.jpg" } ]
                            }
                          }
                        }
                      }
                    }
                  }
                }
              ]
            }
        """.trimIndent()
        val profile = YtMusicAuth.parseAccountMenu(json)
        assertNotNull(profile)
        assertEquals("YANDE~", profile?.name)
        assertEquals("@yande", profile?.handle)
        assertEquals("https://yt3.example/avatar.jpg", profile?.avatarUrl)
    }
}
