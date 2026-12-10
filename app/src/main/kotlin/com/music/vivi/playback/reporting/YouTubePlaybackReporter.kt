/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.playback.reporting

import com.music.innertube.InnerTube
import com.music.innertube.YouTube
import com.music.innertube.utils.parseCookieString
import com.music.innertube.utils.sha1
import com.music.vivi.utils.YTPlayerUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.abs

internal data class PlaybackTrackingInfo(
    val clientPlaybackNonce: String,
    val playbackUrl: String?,
    val watchtimeUrl: String?,
    val scheduledFlushWalltimeSeconds: List<Int>?,
    val defaultFlushIntervalSeconds: Int?,
    val resolvedAtEpochMs: Long,
)

internal data class PlaybackReportingResource(
    val videoId: String,
    val clientName: String,
    val formatItag: Int?,
    val playbackTracking: PlaybackTrackingInfo?,
)

internal data class PlaybackSessionIdentity(
    val authSnapshot: InnerTube.AuthSnapshot,
    val accountKey: String?,
)

internal interface YouTubePlaybackTrackingGateway {
    fun currentIdentity(): PlaybackSessionIdentity
    fun isIdentityCurrent(identity: PlaybackSessionIdentity): Boolean
    fun isPlaybackReportingEnabled(): Boolean
    fun isQueueOfflineEnabled(): Boolean
    fun isNetworkConnected(): Boolean
    fun newClientPlaybackNonce(): String

    suspend fun getPlaybackTracking(
        videoId: String,
        clientPlaybackNonce: String,
        identity: PlaybackSessionIdentity,
    ): PlaybackTrackingInfo?

    suspend fun registerPlayback(
        playbackTrackingUrl: String,
        clientPlaybackNonce: String,
        currentMediaTime: String,
        format: Int?,
        identity: PlaybackSessionIdentity,
    ): Boolean

    suspend fun registerWatchtime(
        watchtimeTrackingUrl: String,
        clientPlaybackNonce: String,
        startTimes: String,
        endTimes: String,
        currentMediaTime: String,
        realTime: String,
        final: Boolean,
        format: Int?,
        identity: PlaybackSessionIdentity,
    ): Boolean
}

internal class ViViXYouTubePlaybackTrackingGateway(
    private val ytmSyncProvider: () -> Boolean,
    private val pauseHistoryProvider: () -> Boolean,
    private val queueOfflineProvider: () -> Boolean,
    private val networkConnectedProvider: () -> Boolean,
) : YouTubePlaybackTrackingGateway {

    override fun currentIdentity(): PlaybackSessionIdentity {
        val snapshot = YouTube.captureAuthSnapshot()
        val key = computeAccountKey(snapshot)
        return PlaybackSessionIdentity(authSnapshot = snapshot, accountKey = key)
    }

    override fun isIdentityCurrent(identity: PlaybackSessionIdentity): Boolean {
        val current = currentIdentity()
        return current.accountKey != null && current.accountKey == identity.accountKey
    }

    override fun isPlaybackReportingEnabled(): Boolean =
        YouTube.isLoggedIn && ytmSyncProvider() && !pauseHistoryProvider()

    override fun isQueueOfflineEnabled(): Boolean = queueOfflineProvider()

    override fun isNetworkConnected(): Boolean = networkConnectedProvider()

    override fun newClientPlaybackNonce(): String = YouTube.generateCpn()

    override suspend fun getPlaybackTracking(
        videoId: String,
        clientPlaybackNonce: String,
        identity: PlaybackSessionIdentity,
    ): PlaybackTrackingInfo? {
        if (!isNetworkConnected()) return null
        val playerResponse = YouTube.player(
            videoId = videoId,
            playlistId = null,
            client = com.music.innertube.models.YouTubeClient.WEB_REMIX,
            authOverride = identity.authSnapshot,
        ).getOrNull() ?: return null
        val tracking = playerResponse.playbackTracking ?: return null
        return PlaybackTrackingInfo(
            clientPlaybackNonce = clientPlaybackNonce,
            playbackUrl = tracking.videostatsPlaybackUrl?.baseUrl,
            watchtimeUrl = tracking.videostatsWatchtimeUrl?.baseUrl,
            scheduledFlushWalltimeSeconds = tracking.videostatsScheduledFlushWalltimeSeconds,
            defaultFlushIntervalSeconds = tracking.videostatsDefaultFlushIntervalSeconds,
            resolvedAtEpochMs = System.currentTimeMillis(),
        )
    }

    override suspend fun registerPlayback(
        playbackTrackingUrl: String,
        clientPlaybackNonce: String,
        currentMediaTime: String,
        format: Int?,
        identity: PlaybackSessionIdentity,
    ): Boolean {
        if (!isPlaybackReportingEnabled() || !isIdentityCurrent(identity)) return false
        return YouTube.registerPlaybackWithSession(
            playbackTrackingUrl = playbackTrackingUrl,
            clientPlaybackNonce = clientPlaybackNonce,
            currentMediaTime = currentMediaTime,
            format = format,
            authSnapshot = identity.authSnapshot,
        )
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
        if (!isPlaybackReportingEnabled() || !isIdentityCurrent(identity)) return false
        return YouTube.registerWatchtimeWithSession(
            watchtimeTrackingUrl = watchtimeTrackingUrl,
            clientPlaybackNonce = clientPlaybackNonce,
            startTimes = startTimes,
            endTimes = endTimes,
            currentMediaTime = currentMediaTime,
            realTime = realTime,
            final = final,
            format = format,
            authSnapshot = identity.authSnapshot,
        )
    }

    companion object {
        fun computeAccountKey(snapshot: InnerTube.AuthSnapshot): String? {
            val rawCookie = snapshot.cookie?.takeIf { it.isNotBlank() } ?: return null
            if (!YouTube.hasSapCookieAuth(rawCookie)) return null
            val dataSync = snapshot.dataSyncId?.takeIf { it.isNotBlank() }
            if (dataSync != null) return "datasync:$dataSync"
            val cookieMap = parseCookieString(rawCookie)
            val sapisid = cookieMap["SAPISID"]
                ?: cookieMap["__Secure-3PAPISID"]
                ?: cookieMap["__Secure-1PAPISID"]
                ?: return null
            return "sapisid:${sha1(sapisid).take(16)}"
        }
    }
}

internal sealed interface PlaybackReporterPingResult {
    val clientPlaybackNonce: String
    val success: Boolean

    data class Start(
        override val clientPlaybackNonce: String,
        override val success: Boolean,
    ) : PlaybackReporterPingResult

    data class Watchtime(
        override val clientPlaybackNonce: String,
        override val success: Boolean,
        val segments: List<Pair<Long, Long>>,
        val final: Boolean,
    ) : PlaybackReporterPingResult
}

internal class YouTubePlaybackReporter(
    parentScope: CoroutineScope,
    private val gateway: YouTubePlaybackTrackingGateway,
    internal val store: PendingYouTubePlaybackReportStore = PendingYouTubePlaybackReportStore(),
    networkConnectedFlow: StateFlow<Boolean> = MutableStateFlow(true),
    extraWakeSignals: Flow<Unit> = emptyFlow(),
    private val monotonicTimeMs: () -> Long = { System.nanoTime() / 1_000_000L },
    private val epochTimeMs: () -> Long = { System.currentTimeMillis() },
    private val replayDelay: suspend (Long) -> Unit = { delay(it.coerceAtMost(2_000L)) },
    private val retryDelay: suspend (Long) -> Unit = { delay(it) },
    private val onPingResult: (PlaybackReporterPingResult) -> Unit = {},
    private val onPlaybackRegistered: (String) -> Unit = {},
) {
    internal sealed interface Ping {
        data class Start(val currentMediaTimeMs: Long) : Ping

        data class Watchtime(
            val segments: WatchTimeSegments.Drained,
            val currentMediaTimeMs: Long,
            val realTimeMs: Long,
            val final: Boolean,
        ) : Ping
    }

    private inner class Session(
        var playbackInstanceId: Long,
        val reportingGeneration: Long,
        val videoId: String,
        val clientName: String,
        val clientPlaybackNonce: String,
        val initialTracking: PlaybackTrackingInfo?,
        val identity: PlaybackSessionIdentity,
        var format: Int?,
    ) {
        val pendingGeneration = store.generation
        val accountKey = identity.accountKey
        val startedAtMs = monotonicTimeMs()
        val segments = WatchTimeSegments()
        val pings = Channel<Ping>(Channel.UNLIMITED)
        var schedule = initialTracking?.toSchedule() ?: WatchTimeSchedule(null, null)
        var deferred = false
        var lastAcknowledgedOffsetMs = 0L
        var lastCheckpointMs = 0L
        var nextScheduledFlush = 0
        var accumulating = false
        var wasRendering = false
        var finished = false
        var lastRenderingPositionMs: Long? = null
        var lastRenderingSampleAtMs: Long? = null

        fun realTimeMs(): Long = (monotonicTimeMs() - startedAtMs).coerceAtLeast(0L)
    }

    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]) + Dispatchers.IO)
    private val lock = ReentrantLock()
    private val pendingDrainLock = ReentrantLock()
    private val consumerJobs = mutableSetOf<Job>()
    private val activePendingIds = mutableSetOf<String>()
    private val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    private var session: Session? = null
    private var reportingEnabled = true
    private var reportingGeneration = 0L
    private var pendingDrainJob: Job? = null
    private var pendingDrainAttempt: CompletableDeferred<Unit>? = null

    init {
        scope.launch {
            merge(
                store.changes.let { flow ->
                    kotlinx.coroutines.flow.flow {
                        flow.collect { emit(Unit) }
                    }
                },
                kotlinx.coroutines.flow.flow {
                    networkConnectedFlow.collect { connected ->
                        if (connected) emit(Unit)
                    }
                },
                extraWakeSignals,
            ).collect {
                wakeChannel.trySend(Unit)
            }
        }
        startPendingDrain()
    }

    fun notifyEnvironmentChanged() {
        val shouldFinish = lock.withLock {
            if (!gateway.isPlaybackReportingEnabled()) {
                session?.let {
                    reportingGeneration++
                    finishLocked(it, endPositionMs = null)
                }
                true
            } else {
                false
            }
        }
        if (!shouldFinish) {
            wakeChannel.trySend(Unit)
        }
    }

    fun setReportingEnabled(enabled: Boolean) {
        lock.withLock {
            if (reportingEnabled == enabled) return
            reportingEnabled = enabled
            reportingGeneration++
            if (!enabled) session?.let { finishLocked(it, endPositionMs = null) }
        }
    }

    fun onPlaybackSample(
        playbackInstanceId: Long,
        resource: PlaybackReportingResource?,
        positionMs: Long,
        isRendering: Boolean,
        wantsPlayback: Boolean,
        playbackSpeed: Float,
    ) {
        lock.withLock {
            if (!reportingEnabled) return
            if (!gateway.isPlaybackReportingEnabled()) {
                session?.let {
                    reportingGeneration++
                    finishLocked(it, endPositionMs = null)
                }
                return
            }
            val current = session
            val currentIdentity = gateway.currentIdentity()
            if (current != null &&
                (current.playbackInstanceId != playbackInstanceId || current.accountKey != currentIdentity.accountKey)
            ) {
                finishLocked(current, endPositionMs = null)
            }

            var active = session
            if (active == null) {
                val validResource = resource ?: return
                if (!isRendering || playbackInstanceId <= 0L) return
                val tracking = validResource.playbackTracking?.takeIf { isFresh(it) }
                val newSession =
                    Session(
                        playbackInstanceId = playbackInstanceId,
                        reportingGeneration = reportingGeneration,
                        videoId = validResource.videoId,
                        clientName = validResource.clientName,
                        clientPlaybackNonce = tracking?.clientPlaybackNonce ?: gateway.newClientPlaybackNonce(),
                        initialTracking = tracking,
                        identity = currentIdentity,
                        format = validResource.formatItag,
                    )
                newSession.accumulating = true
                newSession.wasRendering = true
                newSession.segments.onPlay(positionMs)
                newSession.lastRenderingPositionMs = positionMs
                newSession.lastRenderingSampleAtMs = monotonicTimeMs()
                session = newSession
                pendingDrainLock.withLock {
                    newSession.pendingId()?.let { activePendingIds += it }
                }
                newSession.pings.trySend(Ping.Start(positionMs.coerceAtLeast(0L)))
                val consumer = scope.launch { consume(newSession) }
                consumerJobs += consumer
                consumer.invokeOnCompletion {
                    lock.withLock {
                        consumerJobs -= consumer
                    }
                    newSession.pendingId()?.let { id ->
                        pendingDrainLock.withLock { activePendingIds -= id }
                    }
                    wakeChannel.trySend(Unit)
                }
                active = newSession
            } else if (resource?.formatItag != null && active.format == null) {
                active.format = resource.formatItag
            }

            if (!wantsPlayback || !isRendering) {
                interruptLocked(active, positionMs)
                return
            }
            if (!active.wasRendering) skipOverdueFlushes(active)
            if (!active.accumulating) {
                active.segments.onPlay(positionMs)
                active.accumulating = true
            } else if (hasPositionDiscontinuity(active, positionMs, playbackSpeed)) {
                active.segments.onSeek(active.segments.lastKnownPositionMs(), positionMs, continuePlaying = true)
                enqueueWatchtimeLocked(active, positionMs, final = false)
            } else {
                active.segments.onProgress(positionMs)
            }
            active.wasRendering = true
            active.lastRenderingPositionMs = positionMs
            active.lastRenderingSampleAtMs = monotonicTimeMs()
            flushScheduledWatchtime(active, positionMs)
        }
    }

    fun onSeek(
        playbackInstanceId: Long,
        fromPositionMs: Long,
        toPositionMs: Long,
        continuePlaying: Boolean,
    ) {
        lock.withLock {
            val active = session?.takeIf { it.playbackInstanceId == playbackInstanceId } ?: return
            val keepAccumulating = continuePlaying && active.wasRendering
            active.segments.onSeek(fromPositionMs, toPositionMs, keepAccumulating)
            active.accumulating = keepAccumulating
            active.lastRenderingPositionMs = null
            active.lastRenderingSampleAtMs = null
            if (abs(toPositionMs - fromPositionMs) >= REAL_SEEK_MIN_MS) {
                enqueueWatchtimeLocked(active, toPositionMs, final = false)
            }
        }
    }

    fun onPlaybackInterrupted(
        playbackInstanceId: Long,
        positionMs: Long,
    ) {
        lock.withLock {
            val active = session?.takeIf { it.playbackInstanceId == playbackInstanceId } ?: return
            interruptLocked(active, positionMs)
        }
    }

    fun onPlaybackEnded(
        playbackInstanceId: Long,
        positionMs: Long,
    ) {
        lock.withLock {
            val active = session?.takeIf { it.playbackInstanceId == playbackInstanceId } ?: return
            finishLocked(active, positionMs)
        }
    }

    fun onPlaybackStopped(
        playbackInstanceId: Long,
        positionMs: Long,
    ) {
        lock.withLock {
            val active = session?.takeIf { it.playbackInstanceId == playbackInstanceId } ?: return
            finishLocked(active, positionMs)
        }
    }

    suspend fun awaitPendingPings() {
        lock.withLock { consumerJobs.toList() }.joinAll()
        pendingDrainLock.withLock { pendingDrainAttempt }?.await()
    }

    fun close() {
        lock.withLock {
            session?.let { finishLocked(it, endPositionMs = null) }
        }
        scope.coroutineContext[Job]?.cancel()
    }

    private fun flushScheduledWatchtime(
        active: Session,
        positionMs: Long,
    ) {
        if (active.deferred) {
            if (active.realTimeMs() - active.lastCheckpointMs >= OFFLINE_CHECKPOINT_MS) {
                active.lastCheckpointMs = active.realTimeMs()
                enqueueWatchtimeLocked(active, positionMs, final = false)
            }
            return
        }
        val dueAt = active.schedule.flushOffsetMs(active.nextScheduledFlush) ?: return
        if (active.realTimeMs() < dueAt) return
        active.nextScheduledFlush++
        enqueueWatchtimeLocked(active, positionMs, final = false)
    }

    private fun skipOverdueFlushes(active: Session) {
        while (true) {
            val dueAt = active.schedule.flushOffsetMs(active.nextScheduledFlush) ?: return
            if (dueAt > active.realTimeMs()) return
            active.nextScheduledFlush++
        }
    }

    private fun interruptLocked(
        active: Session,
        positionMs: Long,
    ) {
        if (active.accumulating) {
            active.segments.onPause(positionMs)
            active.accumulating = false
            enqueueWatchtimeLocked(active, positionMs, final = false)
        }
        active.wasRendering = false
        active.lastRenderingPositionMs = null
        active.lastRenderingSampleAtMs = null
    }

    private fun hasPositionDiscontinuity(
        active: Session,
        positionMs: Long,
        playbackSpeed: Float,
    ): Boolean {
        val previousPositionMs = active.lastRenderingPositionMs ?: return false
        val previousSampleMs = active.lastRenderingSampleAtMs ?: return false
        return isPlaybackPositionDiscontinuity(
            previousPositionMs = previousPositionMs,
            positionMs = positionMs,
            elapsedRealtimeMs = (monotonicTimeMs() - previousSampleMs).coerceAtLeast(0L),
            playbackSpeed = playbackSpeed,
        )
    }

    private fun enqueueWatchtimeLocked(
        active: Session,
        currentMediaTimeMs: Long,
        final: Boolean,
    ) {
        val drained =
            active.segments.drain(
                currentPositionMs = currentMediaTimeMs,
                continuePlaying = active.accumulating && !final,
            ) ?: return
        active.pings.trySend(
            Ping.Watchtime(
                segments = drained,
                currentMediaTimeMs = currentMediaTimeMs.coerceAtLeast(0L),
                realTimeMs = active.realTimeMs(),
                final = final,
            ),
        )
    }

    private fun finishLocked(
        active: Session,
        endPositionMs: Long?,
    ) {
        if (active.finished) return
        active.finished = true
        if (session === active) session = null
        val lastKnownPositionMs = active.segments.lastKnownPositionMs()
        val end = endPositionMs?.takeIf { it >= 0L }?.coerceAtLeast(lastKnownPositionMs) ?: lastKnownPositionMs
        active.segments.onPause(end)
        active.accumulating = false
        val drained = active.segments.drain(end, continuePlaying = false)
        active.pings.trySend(
            Ping.Watchtime(
                segments =
                    drained
                        ?: WatchTimeSegments.Drained(
                            startSeconds = WatchTimeSegments.formatSeconds(end),
                            endSeconds = WatchTimeSegments.formatSeconds(end),
                            segments = emptyList(),
                        ),
                currentMediaTimeMs = end,
                realTimeMs = active.realTimeMs(),
                final = true,
            ),
        )
        active.pings.close()
    }

    private fun persist(
        active: Session,
        ping: Ping,
    ) {
        if (!gateway.isQueueOfflineEnabled() || !isReportingEnabled(active)) return
        val accountKey = active.accountKey ?: return
        val pending = ping.toPending()
        store.append(
            PendingYouTubePlaybackReport(
                id = "$accountKey:${active.clientPlaybackNonce}",
                accountKey = accountKey,
                videoId = active.videoId,
                clientPlaybackNonce = active.clientPlaybackNonce,
                format = active.format,
                pings = emptyList(),
                lastAcknowledgedOffsetMs = active.lastAcknowledgedOffsetMs,
            ),
            pending,
            expectedGeneration = active.pendingGeneration,
        )
    }

    private suspend fun consume(active: Session) {
        try {
            val initial = active.initialTracking?.takeIf { isFresh(it) }
            val tracking =
                if (!isReportingEnabled(active)) {
                    null
                } else {
                    initial
                        ?: try {
                            gateway.getPlaybackTracking(
                                videoId = active.videoId,
                                clientPlaybackNonce = active.clientPlaybackNonce,
                                identity = active.identity,
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                }
            if (tracking != null) {
                lock.withLock {
                    if (!active.finished) active.schedule = tracking.toSchedule()
                }
            }

            var opened = false
            var registeredCallbackSent = false
            lock.withLock { active.deferred = tracking?.playbackUrl == null }

            for (ping in active.pings) {
                if (!isReportingEnabled(active)) {
                    active.pendingId()?.let { id ->
                        store.removeAll(setOf(id), active.pendingGeneration)
                    }
                    onPingResult(ping.result(active.clientPlaybackNonce, success = false))
                    continue
                }
                if (lock.withLock { active.deferred }) {
                    persist(active, ping)
                    onPingResult(ping.result(active.clientPlaybackNonce, success = false))
                    continue
                }
                val success =
                    try {
                        when (ping) {
                            is Ping.Start -> {
                                val playbackUrl = tracking?.playbackUrl
                                if (playbackUrl == null) {
                                    false
                                } else {
                                    gateway
                                        .registerPlayback(
                                            playbackTrackingUrl = playbackUrl,
                                            clientPlaybackNonce = active.clientPlaybackNonce,
                                            currentMediaTime = WatchTimeSegments.formatSeconds(ping.currentMediaTimeMs),
                                            format = lock.withLock { active.format },
                                            identity = active.identity,
                                        ).also {
                                            opened = it
                                            if (it && !registeredCallbackSent) {
                                                registeredCallbackSent = true
                                                onPlaybackRegistered(active.videoId)
                                            }
                                        }
                                }
                            }

                            is Ping.Watchtime -> {
                                val watchtimeUrl = tracking?.watchtimeUrl
                                opened && watchtimeUrl != null &&
                                    gateway.registerWatchtime(
                                        watchtimeTrackingUrl = watchtimeUrl,
                                        clientPlaybackNonce = active.clientPlaybackNonce,
                                        startTimes = ping.segments.startSeconds,
                                        endTimes = ping.segments.endSeconds,
                                        currentMediaTime = WatchTimeSegments.formatSeconds(ping.currentMediaTimeMs),
                                        realTime = WatchTimeSegments.formatSeconds(ping.realTimeMs),
                                        final = ping.final,
                                        format = lock.withLock { active.format },
                                        identity = active.identity,
                                    )
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        false
                    }
                onPingResult(ping.result(active.clientPlaybackNonce, success))
                if (success) {
                    active.lastAcknowledgedOffsetMs = ping.toPending().offsetMs
                } else {
                    lock.withLock { active.deferred = true }
                    persist(active, ping)
                }
            }
        } finally {
            active.pings.close()
        }
    }

    private fun isReportingEnabled(active: Session): Boolean =
        lock.withLock { reportingEnabled && active.reportingGeneration == reportingGeneration } &&
            gateway.isPlaybackReportingEnabled() &&
            active.pendingGeneration == store.generation &&
            gateway.isIdentityCurrent(active.identity)

    private fun isFresh(tracking: PlaybackTrackingInfo): Boolean {
        val ageMs = epochTimeMs() - tracking.resolvedAtEpochMs
        return ageMs in 0L..TRACKING_MAX_AGE_MS && tracking.playbackUrl != null
    }

    private fun PlaybackTrackingInfo.toSchedule() =
        WatchTimeSchedule(
            scheduledSeconds = scheduledFlushWalltimeSeconds,
            defaultIntervalSeconds = defaultFlushIntervalSeconds,
        )

    private fun Session.pendingId(): String? = accountKey?.let { "$it:$clientPlaybackNonce" }

    private fun Ping.toPending(): PendingYouTubePlaybackPing =
        when (this) {
            is Ping.Start -> PendingYouTubePlaybackPing.Start(0L, currentMediaTimeMs)
            is Ping.Watchtime ->
                PendingYouTubePlaybackPing.Watchtime(
                    offsetMs = realTimeMs,
                    startSeconds = segments.startSeconds,
                    endSeconds = segments.endSeconds,
                    currentMediaTimeMs = currentMediaTimeMs,
                    realTimeMs = realTimeMs,
                    final = final,
                    segments = segments.segments,
                )
        }

    private fun startPendingDrain() {
        pendingDrainLock.withLock {
            if (pendingDrainJob?.isActive == true) return
            val firstAttempt = CompletableDeferred<Unit>()
            pendingDrainAttempt = firstAttempt
            pendingDrainJob =
                scope.launch {
                    var attempt = firstAttempt
                    try {
                        while (true) {
                            val nextDelay = drainPending()
                            attempt.complete(Unit)
                            if (nextDelay == null) {
                                wakeChannel.receive()
                            } else {
                                coroutineScope {
                                    val deadline = launch { retryDelay(nextDelay) }
                                    try {
                                        select<Unit> {
                                            wakeChannel.onReceive { }
                                            deadline.onJoin { }
                                        }
                                    } finally {
                                        deadline.cancel()
                                    }
                                }
                            }
                            attempt = CompletableDeferred()
                            pendingDrainLock.withLock { pendingDrainAttempt = attempt }
                        }
                    } finally {
                        attempt.complete(Unit)
                    }
                }
        }
    }

    private suspend fun drainPending(): Long? {
        if (!gateway.isNetworkConnected()) return null
        val identity = gateway.currentIdentity()
        val accountKey = identity.accountKey ?: return null
        if (!gateway.isQueueOfflineEnabled() || !gateway.isPlaybackReportingEnabled()) return null

        for (report in store.all()) {
            if (report.accountKey != accountKey) continue
            if (report.pings.isEmpty()) {
                if (pendingDrainLock.withLock { report.id !in activePendingIds }) {
                    store.removeIfEmpty(report.id)
                }
                continue
            }
            if (report.nextAttemptAtMs > epochTimeMs()) continue
            if (!isReplayCurrent(accountKey)) return null
            if (!canReplayPending(report.id)) continue

            val tracking =
                try {
                    gateway.getPlaybackTracking(
                        videoId = report.videoId,
                        clientPlaybackNonce = report.clientPlaybackNonce,
                        identity = identity,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            if (!isReplayCurrent(accountKey)) return null
            if (!canReplayPending(report.id)) continue
            if (tracking?.playbackUrl == null) {
                store.markRetry(report.id, epochTimeMs())
                break
            }

            var opened = report.pings.none { it is PendingYouTubePlaybackPing.Start }
            var previousOffset = report.lastAcknowledgedOffsetMs
            for (ping in report.pings) {
                val waitMs = (ping.offsetMs - previousOffset).coerceAtLeast(0L)
                if (waitMs > 0L) replayDelay(waitMs)
                previousOffset = ping.offsetMs
                if (!isReplayCurrent(accountKey)) return null
                if (!canReplayPending(report.id)) break
                val stillQueued = store.all().any { it.id == report.id && ping in it.pings }
                if (!stillQueued) break

                val success =
                    try {
                        submitPendingPing(report, ping, tracking, opened, identity)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        false
                    }
                if (!isReplayCurrent(accountKey)) return null
                if (!canReplayPending(report.id)) break
                if (!success) {
                    store.markRetry(report.id, epochTimeMs())
                    break
                }
                if (ping is PendingYouTubePlaybackPing.Start) {
                    opened = true
                    onPlaybackRegistered(report.videoId)
                }
                store.removePing(
                    report.id,
                    ping,
                    retainEmpty = pendingDrainLock.withLock { report.id in activePendingIds },
                )
            }
        }
        return store
            .all()
            .filter { it.accountKey == accountKey && it.pings.isNotEmpty() }
            .minOfOrNull { (it.nextAttemptAtMs - epochTimeMs()).takeIf { remaining -> remaining > 0L } ?: BASE_RETRY_MS }
    }

    private fun canReplayPending(id: String): Boolean =
        pendingDrainLock.withLock { id !in activePendingIds }

    private fun isReplayCurrent(accountKey: String): Boolean =
        gateway.isQueueOfflineEnabled() &&
            gateway.isPlaybackReportingEnabled() &&
            gateway.currentIdentity().accountKey == accountKey

    private suspend fun submitPendingPing(
        report: PendingYouTubePlaybackReport,
        ping: PendingYouTubePlaybackPing,
        tracking: PlaybackTrackingInfo,
        opened: Boolean,
        identity: PlaybackSessionIdentity,
    ): Boolean =
        when (ping) {
            is PendingYouTubePlaybackPing.Start ->
                gateway.registerPlayback(
                    playbackTrackingUrl = tracking.playbackUrl ?: return false,
                    clientPlaybackNonce = tracking.clientPlaybackNonce,
                    currentMediaTime = WatchTimeSegments.formatSeconds(ping.currentMediaTimeMs),
                    format = report.format,
                    identity = identity,
                )

            is PendingYouTubePlaybackPing.Watchtime -> {
                val watchtimeUrl = tracking.watchtimeUrl
                opened && watchtimeUrl != null &&
                    gateway.registerWatchtime(
                        watchtimeTrackingUrl = watchtimeUrl,
                        clientPlaybackNonce = tracking.clientPlaybackNonce,
                        startTimes = ping.startSeconds,
                        endTimes = ping.endSeconds,
                        currentMediaTime = WatchTimeSegments.formatSeconds(ping.currentMediaTimeMs),
                        realTime = WatchTimeSegments.formatSeconds(ping.realTimeMs),
                        final = ping.final,
                        format = report.format,
                        identity = identity,
                    )
            }
        }

    companion object {
        private const val REAL_SEEK_MIN_MS = 1_000L
        private const val TRACKING_MAX_AGE_MS = 60L * 60L * 1000L
        private const val BASE_RETRY_MS = 30_000L
        private const val OFFLINE_CHECKPOINT_MS = 30_000L
    }
}

private fun YouTubePlaybackReporter.Ping.result(
    clientPlaybackNonce: String,
    success: Boolean,
): PlaybackReporterPingResult =
    when (this) {
        is YouTubePlaybackReporter.Ping.Start ->
            PlaybackReporterPingResult.Start(clientPlaybackNonce, success)

        is YouTubePlaybackReporter.Ping.Watchtime ->
            PlaybackReporterPingResult.Watchtime(clientPlaybackNonce, success, segments.segments, final)
    }

internal fun isPlaybackPositionDiscontinuity(
    previousPositionMs: Long,
    positionMs: Long,
    elapsedRealtimeMs: Long,
    playbackSpeed: Float,
): Boolean {
    val positionDeltaMs = positionMs - previousPositionMs
    val expectedAdvanceMs = (elapsedRealtimeMs.coerceAtLeast(0L) * playbackSpeed.coerceIn(0.1f, 4f)).toLong()
    return positionDeltaMs < -POSITION_DISCONTINUITY_TOLERANCE_MS ||
        positionDeltaMs > expectedAdvanceMs + POSITION_DISCONTINUITY_TOLERANCE_MS
}

private const val POSITION_DISCONTINUITY_TOLERANCE_MS = 1_500L
