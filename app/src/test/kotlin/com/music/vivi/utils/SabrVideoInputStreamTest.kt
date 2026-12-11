package com.music.vivi.utils

import com.metrolist.innertubex.sabr.SabrBootstrap
import com.metrolist.innertubex.sabr.SabrChunk
import com.metrolist.innertubex.sabr.SabrFormatId
import com.metrolist.innertubex.sabr.SabrVideoVariant
import com.music.vivi.constants.VideoQuality
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class SabrVideoInputStreamTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun addMergedRange_mergesOverlappingAndAdjacentRanges() {
        val ranges = mutableListOf<LongRange>()
        ranges.addMergedRange(10L..19L)
        ranges.addMergedRange(0L..9L)
        ranges.addMergedRange(25L..30L)
        ranges.addMergedRange(18L..25L)

        assertEquals(listOf(0L..30L), ranges)
    }

    @Test
    fun readAtMediaPosition_servesMergedChunksAndEofAtMediaSize() {
        val initChunk = SabrChunk(
            data = byteArrayOf(1, 2, 3, 4),
            startRange = 0L,
            isInitialization = true,
            sequenceNumber = null,
            startMs = null,
            durationMs = null,
        )
        val mediaChunk = SabrChunk(
            data = byteArrayOf(5, 6, 7, 8, 9),
            startRange = 4L,
            isInitialization = false,
            sequenceNumber = 1,
            startMs = 0L,
            durationMs = 2000L,
        )
        val stream = SabrVideoInputStream(
            mediaSize = 9L,
            streamFactory = { _, _ -> flowOf(initChunk, mediaChunk) },
            tempDirectory = tempFolder.newFolder(),
        )
        stream.use { sabr ->
            val out = ByteArray(9)
            var total = 0
            while (total < out.size) {
                val n = sabr.readAtMediaPosition(total.toLong(), out, total, out.size - total)
                if (n < 0) break
                total += n
            }
            assertEquals(9, total)
            assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9), out)
            assertEquals(-1, sabr.readAtMediaPosition(9L, out, 0, out.size))
        }
    }

    @Test
    fun midSongSequentialProbe_restartsFromZeroWhenInitialGapBlocksProbe() {
        val initBytes = byteArrayOf(10, 11, 12, 13)
        val earlyBytes = byteArrayOf(20, 21, 22, 23)
        val lateBytes = byteArrayOf(30, 31, 32, 33)
        val requestedStarts = mutableListOf<Long>()

        val stream = SabrVideoInputStream(
            mediaSize = 12L,
            initialPlayerTimeMs = 30_000L,
            seekPrerollMs = 0L,
            streamFactory = { initialMs, _ ->
                requestedStarts += initialMs
                if (initialMs > 0L) {
                    flowOf(
                        SabrChunk(initBytes, startRange = 0L, isInitialization = true, sequenceNumber = null, startMs = null, durationMs = null),
                        SabrChunk(lateBytes, startRange = 8L, isInitialization = false, sequenceNumber = 3, startMs = 30_000L, durationMs = 2000L),
                    )
                } else {
                    flowOf(
                        SabrChunk(initBytes, startRange = 0L, isInitialization = true, sequenceNumber = null, startMs = null, durationMs = null),
                        SabrChunk(earlyBytes, startRange = 4L, isInitialization = false, sequenceNumber = 1, startMs = 0L, durationMs = 2000L),
                        SabrChunk(lateBytes, startRange = 8L, isInitialization = false, sequenceNumber = 3, startMs = 30_000L, durationMs = 2000L),
                    )
                }
            },
            tempDirectory = tempFolder.newFolder(),
        )
        stream.use { sabr ->
            val buf = ByteArray(4)
            sabr.seekToMediaPosition(4L)
            assertEquals(4, sabr.readAtMediaPosition(4L, buf, 0, 4))
            assertArrayEquals(earlyBytes, buf)
            assertTrue(requestedStarts.contains(30_000L))
            assertTrue(requestedStarts.contains(0L))
        }
    }

    @Test
    fun producerFailure_propagatesAsIoException() {
        val stream = SabrVideoInputStream(
            mediaSize = null,
            streamFactory = { _, _ ->
                flow {
                    throw IllegalStateException("boom")
                }
            },
            tempDirectory = tempFolder.newFolder(),
        )
        stream.use { sabr ->
            try {
                sabr.readAtMediaPosition(0L, ByteArray(4), 0, 4)
                fail("Expected IOException")
            } catch (expected: IOException) {
                assertTrue(expected.message?.contains("SABR stream failed") == true)
            }
        }
    }

    @Test
    fun sabrStreamsFromBootstrap_exposesAllPlayableVariants() {
        val v360 = SabrVideoVariant(
            format = SabrFormatId(itag = 134),
            width = 640,
            height = 360,
            bitrate = 500_000,
            mimeType = "video/mp4; codecs=\"avc1.4d401e\"",
            contentLengthBytes = 10_000_000L,
        )
        val v1080 = SabrVideoVariant(
            format = SabrFormatId(itag = 137),
            width = 1920,
            height = 1080,
            bitrate = 2_500_000,
            mimeType = "video/mp4; codecs=\"avc1.640028\"",
            contentLengthBytes = 40_000_000L,
        )
        val bootstrap = SabrBootstrap(
            videoId = "kJQP7kiw5Fk",
            serverAbrStreamingUrl = "https://example.invalid/sabr",
            videoPlaybackUstreamerConfig = byteArrayOf(1, 2, 3),
            clientName = 67,
            clientVersion = "1.20260101.00.00",
            audioFormat = SabrFormatId(itag = 251),
            discardVideoFormat = SabrFormatId(itag = 160),
            discardVideoHeight = 144,
            selectedVideoFormat = v1080.format,
            selectedVideoWidth = v1080.width,
            selectedVideoHeight = v1080.height,
            selectedVideoContentLengthBytes = v1080.contentLengthBytes,
            selectedVideoMimeType = v1080.mimeType,
            selectedVideoBitrate = v1080.bitrate,
            durationMs = 240_000L,
            contentLengthBytes = 3_000_000L,
            mimeType = "audio/webm",
            videoVariants = listOf(v360, v1080),
        )
        val data = InnerTubeXPlayer.VideoPlaybackData(
            videoUrl = "sabr-video://kJQP7kiw5Fk",
            headers = emptyMap(),
            videoWidth = 1920,
            videoHeight = 1080,
            videoMimeType = "video/mp4; codecs=\"avc1.640028\"",
            videoBitrate = 2_500_000,
            availableVideoHeights = listOf(360, 1080),
            expiresInSeconds = 1800,
            clientName = "WEB_REMIX",
            requireBoundedRange = false,
            useRangeChunks = false,
            rangeChunkSizeBytes = 0L,
            contentLengthBytes = 40_000_000L,
            isHls = false,
            sabrVideoBootstrap = bootstrap,
        )

        val streams = VideoStreamResolver.sabrStreamsFromBootstrap("kJQP7kiw5Fk", data)
        val streamSet = ResolvedVideoStreamSet(
            videoId = "kJQP7kiw5Fk",
            streams = streams,
            fetchedAtMs = System.currentTimeMillis(),
            expiresInSeconds = 1800,
        )

        val picked360 = VideoStreamResolver.selectStream(streamSet, VideoQuality.Q_360P, isWifi = true)
        val picked1080 = VideoStreamResolver.selectStream(streamSet, VideoQuality.Q_1080P, isWifi = true)
        assertEquals(360, picked360?.height)
        assertEquals(134, picked360?.sabrBootstrap?.selectedVideoFormat?.itag)
        assertTrue(picked360?.isSabr == true)
        assertEquals(1080, picked1080?.height)
        assertEquals(137, picked1080?.sabrBootstrap?.selectedVideoFormat?.itag)
    }
}
