/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.innertube

import com.music.innertube.utils.YouTubeLyricsExtractor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeLyricsExtractorTest {

    @Test
    fun extractLyricsBrowseEndpoint_findsMPLYtTabRegardlessOfIndex() {
        val nextJson = Json.parseToJsonElement(
            """
            {
              "contents": {
                "singleColumnMusicWatchNextResultsRenderer": {
                  "tabbedRenderer": {
                    "watchNextTabbedResultsRenderer": {
                      "tabs": [
                        { "tabRenderer": { "title": "Up next" } },
                        { "tabRenderer": { "title": "Related", "endpoint": { "browseEndpoint": { "browseId": "MPRR_123" } } } },
                        { "tabRenderer": { "title": "Lyrics", "endpoint": { "browseEndpoint": { "browseId": "MPLYt_abc123", "params": "p1" } } } }
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent()
        ).jsonObject

        val endpoint = YouTubeLyricsExtractor.extractLyricsBrowseEndpoint(nextJson)
        assertNotNull(endpoint)
        assertEquals("MPLYt_abc123", endpoint?.browseId)
        assertEquals("p1", endpoint?.params)
    }

    @Test
    fun extractTimedLyrics_handlesNestedTimedLyricsDataAndFormatsLrc() {
        val browseJson = Json.parseToJsonElement(
            """
            {
              "contents": {
                "elementRenderer": {
                  "newElement": {
                    "type": {
                      "componentType": {
                        "model": {
                          "timedLyricsModel": {
                            "lyricsData": {
                              "timedLyricsData": [
                                {
                                  "lyricLine": "First line",
                                  "cueRange": {
                                    "startTimeMilliseconds": "1250",
                                    "endTimeMilliseconds": "4500"
                                  }
                                },
                                {
                                  "lyricLine": "",
                                  "cueRange": {
                                    "startTimeMilliseconds": "4600",
                                    "endTimeMilliseconds": "5000"
                                  }
                                },
                                {
                                  "lyricLine": "Second line",
                                  "cueRange": {
                                    "startTimeMilliseconds": "65040",
                                    "endTimeMilliseconds": "69000"
                                  }
                                }
                              ]
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
            """.trimIndent()
        ).jsonObject

        val timed = YouTubeLyricsExtractor.extractTimedLyrics(browseJson)
        assertEquals(3, timed.size)
        val formatted = YouTubeLyricsExtractor.formatTimedLyricsAsLrc(timed)
        assertEquals("[00:01.250] First line\n[01:05.040] Second line", formatted)
    }

    @Test
    fun formatTimedLyricsAsLrc_returnsNullWhenAllTimestampsZero() {
        val browseJson = Json.parseToJsonElement(
            """
            {
              "frameworkUpdates": {
                "payload": {
                  "timedLyricsData": [
                    {
                      "lyricLine": "Unsynced line 1",
                      "cueRange": { "startTimeMilliseconds": "0", "endTimeMilliseconds": "0" }
                    },
                    {
                      "lyricLine": "Unsynced line 2",
                      "cueRange": { "startTimeMilliseconds": "0", "endTimeMilliseconds": "0" }
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        ).jsonObject

        val timed = YouTubeLyricsExtractor.extractTimedLyrics(browseJson)
        assertEquals(2, timed.size)
        assertNull(YouTubeLyricsExtractor.formatTimedLyricsAsLrc(timed))
    }

    @Test
    fun extractLyricsText_readsDescriptionShelfAnywhereInTree() {
        val browseJson = Json.parseToJsonElement(
            """
            {
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicDescriptionShelfRenderer": {
                                  "description": {
                                    "runs": [
                                      { "text": "Plain line 1\n" },
                                      { "text": "Plain line 2" }
                                    ]
                                  }
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        ).jsonObject

        assertEquals("Plain line 1\nPlain line 2", YouTubeLyricsExtractor.extractLyricsText(browseJson))
    }
}
