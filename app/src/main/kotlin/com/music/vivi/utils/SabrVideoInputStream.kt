package com.music.vivi.utils

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceException
import androidx.media3.datasource.DataSpec
import com.metrolist.innertubex.sabr.SabrChunk
import com.metrolist.innertubex.sabr.SabrProtocolException
import com.metrolist.innertubex.sabr.findSabrProtocolException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.io.RandomAccessFile
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Buffers [SabrChunk] segments into a seekable unlinked temporary file so Media3 ExoPlayer
 * extractors can perform random seeks (container init headers, cue probing, and playback seeks)
 * against a live YouTube SABR stream.
 */
@Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")
class SabrVideoInputStream(
    val mediaSize: Long?,
    private val streamFactory: (initialPlayerTimeMs: Long, playbackPositionMs: () -> Long) -> Flow<SabrChunk>,
    private val startupTimeoutMs: Long = DEFAULT_STARTUP_TIMEOUT_MS,
    private val readTimeoutMs: Long = DEFAULT_READ_TIMEOUT_MS,
    private val seekPrerollMs: Long = VIDEO_SEEK_PREROLL_MS,
    startImmediately: Boolean = true,
    initialPlayerTimeMs: Long = 0L,
    private val tempDirectory: File = File(
        checkNotNull(System.getProperty("java.io.tmpdir")) { "JVM temporary directory is unavailable" },
    ),
) : AutoCloseable {
    private val stateLock = Object()
    private val playbackPositionLock = Object()
    private val cacheCommitLock = Any()
    private var cachePair: Pair<File, RandomAccessFile>? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var playbackPositionMs = initialPlayerTimeMs.coerceAtLeast(0L)
    private var playbackSeekInProgress = false

    @Volatile
    private var closed = false

    @Volatile
    private var failure: Throwable? = null

    private val cachedRanges = mutableListOf<LongRange>()
    private val cachedChunkEndTimes = mutableMapOf<Long, Long>()
    private var readPosition = 0L
    private var completed = false
    private var receivedMedia = false

    @Volatile
    private var producerGeneration = 0L
    private var producer: Job? = null
    private var producerInitialPlayerTimeMs = 0L
    private var awaitingInitialMidSongProbe = false
    private var startupDeadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(startupTimeoutMs)

    init {
        require(mediaSize == null || mediaSize >= 0L) { "SABR media size must not be negative" }
        require(startupTimeoutMs > 0L) { "SABR startup timeout must be positive" }
        require(readTimeoutMs > 0L) { "SABR read timeout must be positive" }
        require(seekPrerollMs >= 0L) { "SABR seek preroll must not be negative" }
        if (startImmediately) {
            val initialStartMs = (playbackPositionMs - seekPrerollMs).coerceAtLeast(0L)
            startProducer(initialStartMs, isInitialMidSongStart = initialStartMs > 0L)
        }
    }

    private fun openCacheLocked(): RandomAccessFile {
        cachePair?.let { return it.second }
        val file = File.createTempFile("vivi-sabr-", ".media", tempDirectory)
        return try {
            val raf = RandomAccessFile(file, "rw")
            // Unlink while keeping the fd open so OS reclaims space automatically even on abrupt exit.
            runCatching { file.delete() }
            cachePair = file to raf
            raf
        } catch (error: Throwable) {
            runCatching { file.delete() }
            throw error
        }
    }

    private fun startIfNeeded(position: Long) {
        if (producer != null || completed || closed || failure != null) return
        val target = synchronized(playbackPositionLock) { (playbackPositionMs - seekPrerollMs).coerceAtLeast(0L) }
        val prefixEnd = cachedEndAt(0L)
        startProducer(if (position == 0L && prefixEnd == null) 0L else maxOf(target, cachedChunkEndTimes[prefixEnd] ?: 0L))
    }

    private fun startProducer(
        initialPlayerTimeMs: Long,
        isInitialMidSongStart: Boolean = false,
    ) {
        val generation = synchronized(stateLock) {
            synchronized(cacheCommitLock) {
                producerGeneration++
                failure = null
                completed = false
                producerInitialPlayerTimeMs = initialPlayerTimeMs
                awaitingInitialMidSongProbe = isInitialMidSongStart && initialPlayerTimeMs > 0L
                if (!receivedMedia) {
                    startupDeadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(startupTimeoutMs)
                }
                producerGeneration
            }
        }
        producer?.cancel()
        producer = scope.launch {
            try {
                streamFactory(initialPlayerTimeMs) { synchronized(playbackPositionLock) { playbackPositionMs } }
                    .collect { append(generation, it) }
                synchronized(stateLock) {
                    if (closed || producerGeneration != generation) return@launch
                    completed = true
                    stateLock.notifyAll()
                }
            } catch (cancelled: CancellationException) {
                recordFailure(generation, cancelled)
            } catch (error: Throwable) {
                recordFailure(generation, error)
            }
        }
    }

    fun readAtMediaPosition(
        position: Long,
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        require(offset >= 0 && length >= 0 && offset <= buffer.size - length) { "Invalid read bounds" }
        require(position >= 0L) { "SABR read position must not be negative" }
        if (length == 0) return 0
        mediaSize?.let {
            require(position <= it) { "SABR read position exceeds media size" }
            if (position == it) return -1
        }

        val count: Int
        synchronized(stateLock) {
            startIfNeeded(position)
            var availableEnd = cachedEndAt(position)
            if (awaitingInitialMidSongProbe && availableEnd != null && position > (cachedEndAt(0L) ?: 0L)) {
                awaitingInitialMidSongProbe = false
            }

            fun canRestartInitialMidSongProbe(): Boolean =
                awaitingInitialMidSongProbe &&
                    receivedMedia &&
                    producerInitialPlayerTimeMs > 0L &&
                    cachedRanges.any { it.first > position }

            var readDeadlineNanos = if (receivedMedia) {
                System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(readTimeoutMs)
            } else {
                startupDeadlineNanos
            }
            while (!closed && failure == null && availableEnd == null && (!completed || canRestartInitialMidSongProbe())) {
                if (canRestartInitialMidSongProbe()) {
                    // Sequential container probes past the init segment need bytes before a nonzero startup offset.
                    startProducer(0L)
                    readDeadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(readTimeoutMs)
                    availableEnd = cachedEndAt(position)
                    continue
                }
                try {
                    val remainingNanos = readDeadlineNanos - System.nanoTime()
                    if (remainingNanos <= 0L) {
                        failure = SocketTimeoutException(
                            if (receivedMedia) {
                                "SABR video stream stalled while waiting for media"
                            } else {
                                "SABR video stream produced no media before startup deadline"
                            },
                        )
                        completed = true
                        break
                    }
                    stateLock.wait(TimeUnit.NANOSECONDS.toMillis(remainingNanos).coerceAtLeast(1L))
                } catch (error: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw InterruptedIOException("SABR read interrupted").apply { initCause(error) }
                }
                availableEnd = cachedEndAt(position)
            }
            if (availableEnd == null) {
                if (!closed && completed && failure == null && (mediaSize != null || cachedRanges.any { it.first > position })) {
                    failure = IOException("SABR stream ended before media byte $position")
                }
                failure?.let { error ->
                    throw IOException("SABR stream failed", error)
                }
            }
            if (closed || availableEnd == null) return -1

            count = minOf(length.toLong(), availableEnd - position).toInt()
        }

        synchronized(cacheCommitLock) {
            if (closed) return -1
            if (Thread.currentThread().isInterrupted) throw InterruptedIOException("SABR read interrupted")
            // RandomAccessFile keeps operations safe across Media3 load cancellations without closing channels.
            val raf = openCacheLocked()
            raf.seek(position)
            raf.readFully(buffer, offset, count)
        }
        return count
    }

    fun seekToMediaPosition(position: Long): Long {
        require(position >= 0L) { "SABR seek position must not be negative" }
        mediaSize?.let { require(position <= it) { "SABR seek position exceeds media size" } }
        synchronized(stateLock) {
            check(!closed) { "SABR stream is closed" }
            readPosition = position
            if (failure?.findSabrProtocolException() != null) return position
            if (producer == null) {
                if (position < (mediaSize ?: Long.MAX_VALUE)) startIfNeeded(position)
                return position
            }
            if (position < (mediaSize ?: Long.MAX_VALUE) && !isFullyCached()) {
                val uncached = cachedEndAt(position) == null
                if (position == 0L && uncached && !receivedMedia && producerInitialPlayerTimeMs > 0L && producer?.isActive == true) {
                    return position
                }
                val targetTimeMs = synchronized(playbackPositionLock) {
                    if (position == 0L && uncached) 0L else (playbackPositionMs - seekPrerollMs).coerceAtLeast(0L)
                }
                val shouldRestart =
                    (
                        targetTimeMs < producerInitialPlayerTimeMs &&
                            (cachedChunkEndTimes[cachedEndAt(position)] ?: Long.MIN_VALUE) < producerInitialPlayerTimeMs
                    ) ||
                        (
                            uncached && (
                                completed || producer?.isActive != true ||
                                    (producerInitialPlayerTimeMs == 0L && targetTimeMs > 0L) ||
                                    (targetTimeMs - producerInitialPlayerTimeMs) >= SEEK_RESTART_THRESHOLD_MS
                            )
                        )
                if (shouldRestart) {
                    startProducer(targetTimeMs)
                }
            }
        }
        return position
    }

    fun updatePlaybackPosition(positionMs: Long) {
        synchronized(playbackPositionLock) {
            if (!playbackSeekInProgress) {
                playbackPositionMs = positionMs.coerceAtLeast(0L)
            }
        }
    }

    fun beginPlaybackSeek(positionMs: Long) {
        synchronized(playbackPositionLock) {
            playbackSeekInProgress = true
            playbackPositionMs = positionMs.coerceAtLeast(0L)
        }
    }

    fun endPlaybackSeek(positionMs: Long) {
        synchronized(playbackPositionLock) {
            playbackPositionMs = positionMs.coerceAtLeast(0L)
            playbackSeekInProgress = false
        }
    }

    override fun close() {
        val toClose: Pair<File, RandomAccessFile>?
        synchronized(stateLock) {
            if (closed) return
            closed = true
            stateLock.notifyAll()
        }
        scope.cancel()
        synchronized(cacheCommitLock) {
            toClose = cachePair
            cachePair = null
        }
        toClose?.let { (file, raf) ->
            runCatching { raf.close() }
            runCatching { file.delete() }
        }
    }

    private fun append(
        generation: Long,
        chunk: SabrChunk,
    ) {
        if (chunk.data.isEmpty()) return
        val endRangeExclusive = chunk.endRangeExclusive
        if (mediaSize != null && endRangeExclusive > mediaSize) {
            throw IOException("SABR stream exceeded its declared media size")
        }
        synchronized(cacheCommitLock) {
            if (closed || producerGeneration != generation) return
            val raf = openCacheLocked()
            val overlapCheckRange = cachedRangesSnapshotForOverlap(chunk.startRange, endRangeExclusive)
            if (overlapCheckRange != null) {
                val (overlapStart, overlapEndExclusive) = overlapCheckRange
                val buf = ByteArray(minOf(8_192L, overlapEndExclusive - overlapStart).toInt())
                var compared = 0L
                while (compared < overlapEndExclusive - overlapStart) {
                    val count = minOf(buf.size.toLong(), overlapEndExclusive - overlapStart - compared).toInt()
                    raf.seek(overlapStart + compared)
                    raf.readFully(buf, 0, count)
                    val chunkOffset = (overlapStart + compared - chunk.startRange).toInt()
                    for (index in 0 until count) {
                        if (buf[index] != chunk.data[chunkOffset + index]) {
                            throw SabrProtocolException(
                                "SABR video chunk ${chunk.sequenceNumber ?: "unknown"} differs at byte ${overlapStart + compared + index}",
                            )
                        }
                    }
                    compared += count
                }
            }
            raf.seek(chunk.startRange)
            raf.write(chunk.data)
        }
        synchronized(stateLock) {
            if (closed || producerGeneration != generation) return
            receivedMedia = true
            cachedRanges.addMergedRange(chunk.startRange until endRangeExclusive)
            val startMs = chunk.startMs
            val durationMs = chunk.durationMs
            if (!chunk.isInitialization && startMs != null && durationMs != null &&
                startMs >= 0L && durationMs > 0L && startMs <= Long.MAX_VALUE - durationMs
            ) {
                cachedChunkEndTimes[endRangeExclusive] = startMs + durationMs
            }
            cachedChunkEndTimes.keys.retainAll(cachedRanges.map { it.last + 1L }.toSet())
            if (mediaSize != null && isFullyCached()) {
                completed = true
            }
            stateLock.notifyAll()
        }
    }

    private fun cachedRangesSnapshotForOverlap(
        start: Long,
        endExclusive: Long,
    ): Pair<Long, Long>? =
        synchronized(stateLock) {
            for (range in cachedRanges) {
                val overlapStart = maxOf(start, range.first)
                val overlapEnd = minOf(endExclusive, range.last + 1L)
                if (overlapStart < overlapEnd) {
                    return@synchronized overlapStart to overlapEnd
                }
            }
            null
        }

    private fun isFullyCached(): Boolean {
        val size = mediaSize ?: return false
        return (cachedEndAt(0L) ?: 0L) >= size
    }

    private fun cachedEndAt(position: Long): Long? = cachedRanges.firstOrNull { position in it }?.let { it.last + 1L }

    private fun recordFailure(
        generation: Long,
        error: Throwable,
    ) {
        synchronized(stateLock) {
            if (closed || producerGeneration != generation) return
            failure = error
            completed = true
            stateLock.notifyAll()
        }
    }

    companion object {
        const val VIDEO_SEEK_PREROLL_MS = 0L
        private const val SEEK_RESTART_THRESHOLD_MS = 15_000L
        private const val DEFAULT_STARTUP_TIMEOUT_MS = 20_000L
        private const val DEFAULT_READ_TIMEOUT_MS = 90_000L
    }
}

/** Inserts [range] and merges it with overlapping or adjacent ranges, keeping the list sorted. */
internal fun MutableList<LongRange>.addMergedRange(range: LongRange) {
    if (range.isEmpty()) return
    this += range
    sortBy(LongRange::first)
    val merged = mutableListOf<LongRange>()
    forEach { current ->
        val previous = merged.lastOrNull()
        if (previous != null && current.first <= previous.last + 1L) {
            merged[merged.lastIndex] = previous.first..maxOf(previous.last, current.last)
        } else {
            merged += current
        }
    }
    clear()
    this += merged
}

/**
 * Media3 [DataSource] reading from an open [SabrVideoInputStream].
 * Closing an individual [DataSpec] read does not close [source]; lifecycle is owned by the caller.
 */
@OptIn(UnstableApi::class)
class SabrVideoDataSource(
    private val source: SabrVideoInputStream,
) : BaseDataSource(/* isNetwork = */ true) {
    private var opened = false
    private var uri: Uri = Uri.EMPTY
    private var readPosition = 0L
    private var bytesRemaining = C.LENGTH_UNSET.toLong()

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        transferInitializing(dataSpec)
        val size = source.mediaSize
        if (size != null && dataSpec.position > size) {
            throw DataSourceException(PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE)
        }
        source.seekToMediaPosition(dataSpec.position)
        readPosition = dataSpec.position
        val availableBytes = size?.minus(dataSpec.position)?.coerceAtLeast(0L)
        bytesRemaining = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() ->
                availableBytes?.let { minOf(dataSpec.length, it) } ?: dataSpec.length
            availableBytes != null -> availableBytes
            else -> C.LENGTH_UNSET.toLong()
        }
        opened = true
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val requestedLength = if (bytesRemaining == C.LENGTH_UNSET.toLong()) {
            length
        } else {
            minOf(length.toLong(), bytesRemaining).toInt()
        }
        val count = source.readAtMediaPosition(readPosition, buffer, offset, requestedLength)
        if (count <= 0) return C.RESULT_END_OF_INPUT
        readPosition += count
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) bytesRemaining -= count
        bytesTransferred(count)
        return count
    }

    override fun getUri(): Uri = uri

    override fun close() {
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}
