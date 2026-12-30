package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.youtube.LikeStatus
import io.github.yada912.yeahear.core.youtube.YtItemKind
import io.github.yada912.yeahear.core.youtube.YtMusicBrowse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YtMusicBrowseTest {
    @Test
    fun parsesHomeChipsAndCarouselShelves() {
        val raw = """
            {
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [{
                    "tabRenderer": {
                      "content": {
                        "sectionListRenderer": {
                          "contents": [
                            {
                              "chipCloudRenderer": {
                                "chips": [
                                  {
                                    "chipCloudChipRenderer": {
                                      "text": { "runs": [{ "text": "Feel good" }] },
                                      "navigationEndpoint": {
                                        "browseEndpoint": { "browseId": "FEmusic_home", "params": "mood_1" }
                                      }
                                    }
                                  }
                                ]
                              }
                            },
                            {
                              "musicCarouselShelfRenderer": {
                                "header": {
                                  "musicCarouselShelfBasicHeaderRenderer": {
                                    "strapline": { "runs": [{ "text": "YANDE~" }] },
                                    "title": { "runs": [{ "text": "Listen again" }] },
                                    "moreContentButton": {
                                      "buttonRenderer": {
                                        "navigationEndpoint": { "browseEndpoint": { "browseId": "FEmusic_history" } }
                                      }
                                    }
                                  }
                                },
                                "contents": [
                                  {
                                    "musicTwoRowItemRenderer": {
                                      "title": { "runs": [{ "text": "Yukihana" }] },
                                      "subtitle": { "runs": [{ "text": "Sir Thomas Browne" }] },
                                      "thumbnailRenderer": {
                                        "musicThumbnailRenderer": {
                                          "thumbnail": { "thumbnails": [{ "url": "https://img.example/y.jpg" }] }
                                        }
                                      },
                                      "navigationEndpoint": {
                                        "watchEndpoint": { "videoId": "abcDEF12345", "playlistId": "RDAMVMabc" }
                                      }
                                    }
                                  },
                                  {
                                    "musicTwoRowItemRenderer": {
                                      "title": { "runs": [{ "text": "RX-0 mix" }] },
                                      "subtitle": { "runs": [{ "text": "Playlist · 40 tracks" }] },
                                      "navigationEndpoint": {
                                        "browseEndpoint": { "browseId": "VLPL12345" }
                                      }
                                    }
                                  }
                                ]
                              }
                            }
                          ]
                        }
                      }
                    }
                  }]
                }
              }
            }
        """.trimIndent()

        val page = YtMusicBrowse.parseBrowsePage(raw)
        assertEquals(1, page.chips.size)
        assertEquals("Feel good", page.chips[0].title)
        assertEquals("mood_1", page.chips[0].params)
        assertEquals(1, page.shelves.size)
        assertEquals("Listen again", page.shelves[0].title)
        assertEquals("YANDE~", page.shelves[0].strapline)
        assertEquals("FEmusic_history", page.shelves[0].moreBrowseId)
        assertEquals(2, page.shelves[0].items.size)
        assertEquals(YtItemKind.SONG, page.shelves[0].items[0].kind)
        assertEquals(YtItemKind.PLAYLIST, page.shelves[0].items[1].kind)

        val userPlaylists = YtMusicBrowse.parseUserPlaylists(page)
        assertEquals(1, userPlaylists.size)
        assertEquals("PL12345", userPlaylists[0].playlistId)
    }

    @Test
    fun parsesWatchNextQueueChipsAndTabs() {
        val raw = """
            {
              "contents": {
                "singleColumnMusicWatchNextResultsRenderer": {
                  "tabbedRenderer": {
                    "watchNextTabbedResultsRenderer": {
                      "tabs": [
                        {
                          "tabRenderer": {
                            "title": "Up next",
                            "content": {
                              "musicQueueRenderer": {
                                "content": {
                                  "playlistPanelRenderer": {
                                    "title": "RX-0 mix",
                                    "playlistId": "RDAMVMxi",
                                    "contents": [
                                      {
                                        "playlistPanelVideoRenderer": {
                                          "videoId": "xiTrack1234",
                                          "selected": true,
                                          "title": { "runs": [{ "text": "XI" }] },
                                          "shortBylineText": { "runs": [{ "text": "Hiroyuki Sawano" }] },
                                          "lengthText": { "runs": [{ "text": "4:19" }] },
                                          "menu": {
                                            "likeButtonRenderer": { "likeStatus": "LIKE" }
                                          }
                                        }
                                      }
                                    ]
                                  }
                                },
                                "subHeaderChipCloud": {
                                  "chipCloudRenderer": {
                                    "chips": [
                                      {
                                        "chipCloudChipRenderer": {
                                          "text": { "runs": [{ "text": "Familiar" }] },
                                          "isSelected": true,
                                          "navigationEndpoint": { "queueUpdateCommand": { "params": "chip_fam" } }
                                        }
                                      }
                                    ]
                                  }
                                }
                              }
                            }
                          }
                        },
                        { "tabRenderer": { "endpoint": { "browseEndpoint": { "browseId": "MPLYt_abc" } } } },
                        { "tabRenderer": { "endpoint": { "browseEndpoint": { "browseId": "MPTRt_xyz" } } } }
                      ]
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val next = YtMusicBrowse.parseWatchNext(raw)
        assertEquals("RX-0 mix", next.playingFromTitle)
        assertEquals("RDAMVMxi", next.playlistId)
        assertEquals(1, next.tracks.size)
        assertEquals("XI", next.tracks[0].title)
        assertEquals(259_000L, next.tracks[0].durationMs)
        assertEquals(LikeStatus.LIKE, next.currentLikeStatus)
        assertEquals("chip_fam", next.automixChips.first().params)
        assertTrue(next.automixChips.first().selected)
        assertEquals("MPLYt_abc", next.lyricsBrowseId)
        assertEquals("MPTRt_xyz", next.relatedBrowseId)
    }

    @Test
    fun parsesBothTimedAndPlainYtMusicLyrics() {
        val timed = """
            {
              "contents": {
                "timedLyricsModel": {
                  "lyricsData": {
                    "timedLyricsData": [
                      { "lyricLine": "First line", "cueRange": { "startTimeMilliseconds": "1200" } },
                      { "lyricLine": "Second line", "cueRange": { "startTimeMilliseconds": "4500" } }
                    ]
                  }
                }
              }
            }
        """.trimIndent()
        val syncedDoc = YtMusicBrowse.parseYtMusicLyrics(timed, "t1")
        assertNotNull(syncedDoc)
        assertTrue(syncedDoc!!.isSynced)
        assertEquals(2, syncedDoc.lines.size)
        assertEquals(1200L, syncedDoc.lines[0].timeMs)

        val plain = """
            {
              "contents": {
                "musicDescriptionShelfRenderer": {
                  "description": { "runs": [{ "text": "Line A\nLine B" }] }
                }
              }
            }
        """.trimIndent()
        val plainDoc = YtMusicBrowse.parseYtMusicLyrics(plain, "t2")
        assertNotNull(plainDoc)
        assertFalse(plainDoc!!.isSynced)
        assertEquals(listOf("Line A", "Line B"), plainDoc.lines.map { it.text })
    }
}
