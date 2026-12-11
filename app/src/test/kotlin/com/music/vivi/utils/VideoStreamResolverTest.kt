package com.music.vivi.utils

import com.music.vivi.constants.VideoQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class VideoStreamResolverTest {
    @Test
    fun parseHlsMasterPlaylistExtractsVariantsAndResolvesRelativeUrls() {
        val manifest = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=1200000,RESOLUTION=854x480,FRAME-RATE=30.0,CODECS="avc1.4d401f"
            480/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2800000,RESOLUTION=1280x720,FRAME-RATE=60.0,CODECS="avc1.4d4020"
            https://cdn.example.com/720/index.m3u8
        """.trimIndent()

        val parsed = VideoStreamResolver.parseHlsMasterPlaylist(
            masterUrl = "https://manifest.example.com/hls/master.m3u8",
            manifest = manifest,
            headers = mapOf("User-Agent" to "test"),
        )

        assertEquals(2, parsed.size)
        assertEquals(VideoQuality.Q_480P, parsed[0].quality)
        assertEquals("https://manifest.example.com/hls/480/index.m3u8", parsed[0].url)
        assertEquals(VideoQuality.Q_720P, parsed[1].quality)
        assertEquals(60, parsed[1].fps)
        assertEquals(true, parsed[1].isHls)
    }

    @Test
    fun selectStreamIgnoresBlankPlaceholders() {
        val concrete480 = ResolvedVideoStream(
            quality = VideoQuality.Q_480P,
            height = 480,
            width = 854,
            fps = 30,
            mimeType = "video/mp4",
            url = "https://cdn.example.com/480.mp4",
            headers = emptyMap(),
            isProgressive = false,
            bitrate = 900_000,
        )
        val placeholder1080 = concrete480.copy(
            quality = VideoQuality.Q_1080P,
            height = 1080,
            width = null,
            url = "",
            bitrate = 0,
        )
        val set = ResolvedVideoStreamSet(
            videoId = "abc123",
            streams = listOf(concrete480, placeholder1080),
            fetchedAtMs = System.currentTimeMillis(),
            expiresInSeconds = 1800,
        )

        val picked = VideoStreamResolver.selectStream(set, VideoQuality.Q_1080P, isWifi = true)
        assertNotNull(picked)
        assertEquals(VideoQuality.Q_480P, picked?.quality)
    }
}
