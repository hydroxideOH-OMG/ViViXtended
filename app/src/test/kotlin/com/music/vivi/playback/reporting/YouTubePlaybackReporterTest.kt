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

        val identity = PlaybackSessionIdentity(
            authSnapshot = InnerTube.AuthSnapshot("SAPISID=abc", "sync1", "vis1", null),
            accountKey = "datasync:sync1",
            fallbackAccountKey = "sapisid:hash1",
        )
        val gateway = FakeTrackingGateway(
            identityProvider = { identity },
            connectedProvider = { connected.value },
            queueOfflineProvider = { queueOfflineEnabled },
            trackingProvider = { videoId, cpn ->
                if (trackingShouldFail) null
                else defaultTracking(cpn, videoId)
            },
            startCalls = startCalls,
            watchtimeCalls = watchtimeCalls,
        )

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

    @Test
    fun nonWebRemixInitialTracking_triggersFreshWebRemixTrackingFetch(): Unit = runBlocking {
        val identity = PlaybackSessionIdentity(
            authSnapshot = InnerTube.AuthSnapshot("SAPISID=abc", "sync1", "vis1", null),
            accountKey = "datasync:sync1",
            fallbackAccountKey = "sapisid:hash1",
        )
        val trackingFetchIds = mutableListOf<String>()
        val usedPlaybackUrls = mutableListOf<String>()
        val gateway = FakeTrackingGateway(
            identityProvider = { identity },
            connectedProvider = { true },
            trackingProvider = { videoId, cpn ->
                trackingFetchIds += videoId
                defaultTracking(cpn, videoId)
            },
            playbackUrlRecorder = { usedPlaybackUrls += it },
        )

        val store = PendingYouTubePlaybackReportStore(InMemoryPendingYouTubeHistoryBacking())
        val parentScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val connected = MutableStateFlow(true)
        val reporter = YouTubePlaybackReporter(
            parentScope = parentScope,
            gateway = gateway,
            store = store,
            networkConnectedFlow = connected,
            monotonicTimeMs = { 1_000L },
            epochTimeMs = { 500L },
            replayDelay = {},
            retryDelay = {},
        )

        val staleIosTracking = PlaybackTrackingInfo(
            clientPlaybackNonce = "stale_cpn",
            playbackUrl = "https://stale-ios.example/playback",
            watchtimeUrl = "https://stale-ios.example/watchtime",
            scheduledFlushWalltimeSeconds = listOf(10),
            defaultFlushIntervalSeconds = 30,
            resolvedAtEpochMs = 100L,
        )
        val resource = PlaybackReportingResource("vid_ios", "IOS", 140, staleIosTracking)
        reporter.onPlaybackSample(1L, resource, 0L, isRendering = true, wantsPlayback = true, playbackSpeed = 1f)
        reporter.awaitPendingPings()

        assertEquals(listOf("vid_ios"), trackingFetchIds)
        assertEquals(listOf("https://music.youtube.com/api/stats/playback?v=vid_ios"), usedPlaybackUrls)

        reporter.close()
        parentScope.cancel()
    }

    @Test
    fun drainPending_continuesPastFailedTrackAndFlushesSubsequentTracks(): Unit = runBlocking {
        val identity = PlaybackSessionIdentity(
            authSnapshot = InnerTube.AuthSnapshot("SAPISID=abc", "sync1", "vis1", null),
            accountKey = "datasync:sync1",
            fallbackAccountKey = "sapisid:hash1",
        )
        val registeredVideos = mutableListOf<String>()
        val gateway = FakeTrackingGateway(
            identityProvider = { identity },
            connectedProvider = { true },
            trackingProvider = { videoId, cpn ->
                if (videoId == "vid_fail") null else defaultTracking(cpn, videoId)
            },
        )

        val store = PendingYouTubePlaybackReportStore(InMemoryPendingYouTubeHistoryBacking())
        store.upsert(
            PendingYouTubePlaybackReport(
                id = "r_fail",
                accountKey = "datasync:sync1",
                videoId = "vid_fail",
                clientPlaybackNonce = "cpn_a",
                format = 140,
                pings = listOf(PendingYouTubePlaybackPing.Start(0L, 0L)),
            )
        )
        store.upsert(
            PendingYouTubePlaybackReport(
                id = "r_ok",
                accountKey = "datasync:sync1",
                videoId = "vid_ok",
                clientPlaybackNonce = "cpn_b",
                format = 140,
                pings = listOf(PendingYouTubePlaybackPing.Start(0L, 0L)),
            )
        )

        val parentScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reporter = YouTubePlaybackReporter(
            parentScope = parentScope,
            gateway = gateway,
            store = store,
            networkConnectedFlow = MutableStateFlow(true),
            monotonicTimeMs = { 1_000L },
            epochTimeMs = { 500L },
            replayDelay = {},
            retryDelay = {},
            onPlaybackRegistered = { registeredVideos += it },
        )

        val result = reporter.forceDrainPending()

        assertEquals(1, result.syncedCount)
        assertEquals(1, result.failedCount)
        assertEquals(listOf("vid_ok"), result.syncedVideoIds)
        assertEquals(listOf("vid_ok"), registeredVideos)
        assertEquals(listOf("vid_fail"), store.all().map { it.videoId })

        reporter.close()
        parentScope.cancel()
    }

    @Test
    fun drainPending_watchtimeOnlyReport_primesPlaybackBeforeWatchtime(): Unit = runBlocking {
        val identity = PlaybackSessionIdentity(
            authSnapshot = InnerTube.AuthSnapshot("SAPISID=abc", "sync1", "vis1", null),
            accountKey = "datasync:sync1",
            fallbackAccountKey = "sapisid:hash1",
        )
        val events = mutableListOf<String>()
        val registeredVideos = mutableListOf<String>()
        val gateway = FakeTrackingGateway(
            identityProvider = { identity },
            connectedProvider = { true },
            trackingProvider = { videoId, cpn -> defaultTracking(cpn, videoId) },
            playbackUrlRecorder = { events += "playback" },
            watchtimeCallsRecorder = { _, _, _ -> events += "watchtime" },
        )

        val store = PendingYouTubePlaybackReportStore(InMemoryPendingYouTubeHistoryBacking())
        store.upsert(
            PendingYouTubePlaybackReport(
                id = "r_wt_only",
                accountKey = "datasync:sync1",
                videoId = "vid_wt_only",
                clientPlaybackNonce = "cpn_wt",
                format = 140,
                pings = listOf(
                    PendingYouTubePlaybackPing.Watchtime(
                        offsetMs = 5_000L,
                        startSeconds = "0.0",
                        endSeconds = "15.0",
                        currentMediaTimeMs = 15_000L,
                        realTimeMs = 15_000L,
                        final = true,
                        segments = listOf(0L to 15_000L),
                    )
                ),
            )
        )

        val parentScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reporter = YouTubePlaybackReporter(
            parentScope = parentScope,
            gateway = gateway,
            store = store,
            networkConnectedFlow = MutableStateFlow(true),
            monotonicTimeMs = { 1_000L },
            epochTimeMs = { 500L },
            replayDelay = {},
            retryDelay = {},
            onPlaybackRegistered = { registeredVideos += it },
        )

        val result = reporter.forceDrainPending()

        assertEquals(1, result.syncedCount)
        assertEquals(listOf("playback", "watchtime"), events)
        assertEquals(listOf("vid_wt_only"), registeredVideos)
        assertTrue(store.all().isEmpty())

        reporter.close()
        parentScope.cancel()
    }

    @Test
    fun drainPending_sapisidReport_drainsUnderMatchingDatasyncIdentity(): Unit = runBlocking {
        val identity = PlaybackSessionIdentity(
            authSnapshot = InnerTube.AuthSnapshot("SAPISID=abc", "sync1", "vis1", null),
            accountKey = "datasync:sync1",
            fallbackAccountKey = "sapisid:hash1",
        )
        val registeredVideos = mutableListOf<String>()
        val gateway = FakeTrackingGateway(
            identityProvider = { identity },
            connectedProvider = { true },
            trackingProvider = { videoId, cpn -> defaultTracking(cpn, videoId) },
        )

        val store = PendingYouTubePlaybackReportStore(InMemoryPendingYouTubeHistoryBacking())
        store.upsert(
            PendingYouTubePlaybackReport(
                id = "r_cold_start",
                accountKey = "sapisid:hash1",
                videoId = "vid_cold_start",
                clientPlaybackNonce = "cpn_cold",
                format = 140,
                pings = listOf(PendingYouTubePlaybackPing.Start(0L, 0L)),
            )
        )

        val parentScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reporter = YouTubePlaybackReporter(
            parentScope = parentScope,
            gateway = gateway,
            store = store,
            networkConnectedFlow = MutableStateFlow(true),
            monotonicTimeMs = { 1_000L },
            epochTimeMs = { 500L },
            replayDelay = {},
            retryDelay = {},
            onPlaybackRegistered = { registeredVideos += it },
        )

        val result = reporter.forceDrainPending()

        assertEquals(1, result.syncedCount)
        assertEquals(listOf("vid_cold_start"), registeredVideos)
        assertTrue(store.all().isEmpty())

        reporter.close()
        parentScope.cancel()
    }

    @Test
    fun forceDrainPending_ignoresBackoffAndReportsCounts(): Unit = runBlocking {
        val identity = PlaybackSessionIdentity(
            authSnapshot = InnerTube.AuthSnapshot("SAPISID=abc", "sync1", "vis1", null),
            accountKey = "datasync:sync1",
            fallbackAccountKey = "sapisid:hash1",
        )
        val gateway = FakeTrackingGateway(
            identityProvider = { identity },
            connectedProvider = { true },
            trackingProvider = { videoId, cpn ->
                if (videoId == "vid_fail") null else defaultTracking(cpn, videoId)
            },
        )

        val store = PendingYouTubePlaybackReportStore(InMemoryPendingYouTubeHistoryBacking())
        store.upsert(
            PendingYouTubePlaybackReport(
                id = "r_backoff",
                accountKey = "datasync:sync1",
                videoId = "vid_backed_off",
                clientPlaybackNonce = "cpn_backoff",
                format = 140,
                pings = listOf(PendingYouTubePlaybackPing.Start(0L, 0L)),
                attemptCount = 3,
                nextAttemptAtMs = 999_999L,
            )
        )
        store.upsert(
            PendingYouTubePlaybackReport(
                id = "r_fail",
                accountKey = "datasync:sync1",
                videoId = "vid_fail",
                clientPlaybackNonce = "cpn_fail",
                format = 140,
                pings = listOf(PendingYouTubePlaybackPing.Start(0L, 0L)),
            )
        )

        val parentScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reporter = YouTubePlaybackReporter(
            parentScope = parentScope,
            gateway = gateway,
            store = store,
            networkConnectedFlow = MutableStateFlow(true),
            monotonicTimeMs = { 1_000L },
            epochTimeMs = { 500L },
            replayDelay = {},
            retryDelay = {},
        )

        val result = reporter.forceDrainPending()

        assertEquals(1, result.syncedCount)
        assertEquals(1, result.failedCount)
        assertEquals(listOf("vid_backed_off"), result.syncedVideoIds)

        reporter.close()
        parentScope.cancel()
    }

    private fun defaultTracking(cpn: String, videoId: String) = PlaybackTrackingInfo(
        clientPlaybackNonce = cpn,
        playbackUrl = "https://music.youtube.com/api/stats/playback?v=$videoId",
        watchtimeUrl = "https://music.youtube.com/api/stats/watchtime?v=$videoId",
        scheduledFlushWalltimeSeconds = listOf(10),
        defaultFlushIntervalSeconds = 30,
        resolvedAtEpochMs = 100L,
    )

    private class FakeTrackingGateway(
        private val identityProvider: () -> PlaybackSessionIdentity,
        private val connectedProvider: () -> Boolean,
        private val queueOfflineProvider: () -> Boolean = { true },
        private val trackingProvider: suspend (String, String) -> PlaybackTrackingInfo?,
        private val startCalls: MutableList<String>? = null,
        private val watchtimeCalls: MutableList<Triple<String, String, Boolean>>? = null,
        private val playbackUrlRecorder: ((String) -> Unit)? = null,
        private val watchtimeCallsRecorder: ((String, String, Boolean) -> Unit)? = null,
    ) : YouTubePlaybackTrackingGateway {
        private var nextCpnSeq = 0

        override fun currentIdentity() = identityProvider()

        override fun isIdentityCurrent(identity: PlaybackSessionIdentity): Boolean {
            val current = identityProvider()
            return current.accountKey == identity.accountKey ||
                (current.fallbackAccountKey != null && current.fallbackAccountKey == identity.fallbackAccountKey)
        }

        override fun isPlaybackReportingEnabled() = true
        override fun isQueueOfflineEnabled() = queueOfflineProvider()
        override fun isNetworkConnected() = connectedProvider()
        override fun newClientPlaybackNonce() = "cpn_${++nextCpnSeq}"

        override suspend fun getPlaybackTracking(
            videoId: String,
            clientPlaybackNonce: String,
            identity: PlaybackSessionIdentity,
        ): PlaybackTrackingInfo? = trackingProvider(videoId, clientPlaybackNonce)

        override suspend fun registerPlayback(
            playbackTrackingUrl: String,
            clientPlaybackNonce: String,
            currentMediaTime: String,
            format: Int?,
            identity: PlaybackSessionIdentity,
        ): Boolean {
            startCalls?.add("$clientPlaybackNonce:$currentMediaTime")
            playbackUrlRecorder?.invoke(playbackTrackingUrl)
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
            watchtimeCalls?.add(Triple(startTimes, endTimes, final))
            watchtimeCallsRecorder?.invoke(startTimes, endTimes, final)
            return true
        }
    }
}
