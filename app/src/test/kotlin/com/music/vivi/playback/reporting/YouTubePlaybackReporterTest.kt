/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.playback.reporting

import com.music.innertube.InnerTube
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubePlaybackReporterTest {

    @Test
    fun watchTimeSegments_mergesOverlapsAndSubtractsReported() {
        val segments = WatchTimeSegments()
        segments.onPlay(0L)
        segments.onProgress(10_000L)
        val first = segments.drain(10_000L, continuePlaying = true)
        assertEquals("0.0", first?.startSeconds)
        assertEquals("10.0", first?.endSeconds)

        segments.onSeek(fromPositionMs = 15_000L, toPositionMs = 5_000L, continuePlaying = true)
        val second = segments.drain(12_000L, continuePlaying = false)
        // 5..10s was already reported; only 10..15s should remain
        assertEquals("10.0", second?.startSeconds)
        assertEquals("15.0", second?.endSeconds)
    }

    @Test
    fun reporter_queuesOfflineAndReplaysWhenConnected(): Unit = runBlocking {
        var nowMonotonic = 1_000L
        val connected = MutableStateFlow(false)
        var trackingShouldFail = true
        var queueOfflineEnabled = true
        val startCalls = mutableListOf<String>()
        val watchtimeCalls = mutableListOf<Triple<String, String, Boolean>>()
        val registeredVideos = mutableListOf<String>()
        var nextCpnSeq = 0

        val identity = PlaybackSessionIdentity(
            authSnapshot = InnerTube.AuthSnapshot("SAPISID=abc", "sync1", "vis1", null),
            accountKey = "datasync:sync1",
        )
        val gateway = object : YouTubePlaybackTrackingGateway {
            override fun currentIdentity() = identity
            override fun isIdentityCurrent(i: PlaybackSessionIdentity) = i.accountKey == identity.accountKey
            override fun isPlaybackReportingEnabled() = true
            override fun isQueueOfflineEnabled() = queueOfflineEnabled
            override fun isNetworkConnected() = connected.value
            override fun newClientPlaybackNonce() = "cpn_${++nextCpnSeq}"

            override suspend fun getPlaybackTracking(
                videoId: String,
                clientPlaybackNonce: String,
                identity: PlaybackSessionIdentity,
            ): PlaybackTrackingInfo? {
                if (trackingShouldFail) return null
                return PlaybackTrackingInfo(
                    clientPlaybackNonce = clientPlaybackNonce,
                    playbackUrl = "https://music.youtube.com/api/stats/playback",
                    watchtimeUrl = "https://music.youtube.com/api/stats/watchtime",
                    scheduledFlushWalltimeSeconds = listOf(10),
                    defaultFlushIntervalSeconds = 30,
                    resolvedAtEpochMs = 100L,
                )
            }

            override suspend fun registerPlayback(
                playbackTrackingUrl: String,
                clientPlaybackNonce: String,
                currentMediaTime: String,
                format: Int?,
                identity: PlaybackSessionIdentity,
            ): Boolean {
                startCalls += "$clientPlaybackNonce:$currentMediaTime"
                return true
            }

            override suspend fun registerWatchtime(
                watchtimeTrackingUrl: String,
                clientPlaybackNonce: String,
                startTimes: String,
                endTimes: String,
                currentMediaTime: String,
                realTime: String,
                final: Boolean,
                format: Int?,
                identity: PlaybackSessionIdentity,
            ): Boolean {
                watchtimeCalls += Triple(startTimes, endTimes, final)
                return true
            }
        }

        val backing = InMemoryPendingYouTubeHistoryBacking()
        val store = PendingYouTubePlaybackReportStore(backing)
        val parentScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reporter = YouTubePlaybackReporter(
            parentScope = parentScope,
            gateway = gateway,
            store = store,
            networkConnectedFlow = connected,
            monotonicTimeMs = { nowMonotonic },
            epochTimeMs = { 500L },
            replayDelay = {},
            retryDelay = {},
            onPlaybackRegistered = { registeredVideos += it },
        )

        val resource = PlaybackReportingResource("vid_123", "WEB_REMIX", 140, null)
        reporter.onPlaybackSample(1L, resource, 0L, isRendering = true, wantsPlayback = true, playbackSpeed = 1f)
        nowMonotonic = 12_000L
        reporter.onPlaybackSample(1L, resource, 11_000L, isRendering = true, wantsPlayback = true, playbackSpeed = 1f)
        reporter.onPlaybackEnded(1L, 11_000L)
        reporter.awaitPendingPings()

        // Should have persisted 1 pending report with Start + final Watchtime, and sent nothing online
        assertTrue(startCalls.isEmpty())
        assertEquals(1, store.all().size)
        assertEquals("vid_123", store.all().first().videoId)

        // Simulate reconnect
        trackingShouldFail = false
        connected.value = true
        reporter.notifyEnvironmentChanged()

        // Give drain coroutine a short moment if needed then awaitPendingPings
        var waited = 0
        while (store.all().isNotEmpty() && waited < 40) {
            kotlinx.coroutines.delay(25L)
            waited++
        }

        assertTrue("Expected offline queue to drain after reconnect", store.all().isEmpty())
        assertEquals(1, startCalls.size)
        assertFalse(watchtimeCalls.isEmpty())
        assertTrue(watchtimeCalls.any { it.first == "0.0" && it.second == "11.0" && it.third })
        assertEquals(listOf("vid_123"), registeredVideos)

        reporter.close()
        parentScope.cancel()
    }
}
