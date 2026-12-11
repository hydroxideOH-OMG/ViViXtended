/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.playback.reporting

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.music.vivi.constants.QueuedYouTubeHistoryJsonKey
import com.music.vivi.utils.cachedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray

@Serializable
internal data class PendingYouTubePlaybackReport(
    val id: String,
    val accountKey: String,
    val videoId: String,
    val clientPlaybackNonce: String,
    val format: Int?,
    val pings: List<PendingYouTubePlaybackPing>,
    val lastAcknowledgedOffsetMs: Long = 0L,
    val attemptCount: Int = 0,
    val nextAttemptAtMs: Long = 0L,
)

@Serializable
internal sealed interface PendingYouTubePlaybackPing {
    val offsetMs: Long

    @Serializable
    data class Start(
        override val offsetMs: Long,
        val currentMediaTimeMs: Long,
    ) : PendingYouTubePlaybackPing

    @Serializable
    data class Watchtime(
        override val offsetMs: Long,
        val startSeconds: String,
        val endSeconds: String,
        val currentMediaTimeMs: Long,
        val realTimeMs: Long,
        val final: Boolean,
        val segments: List<Pair<Long, Long>>,
    ) : PendingYouTubePlaybackPing
}

internal interface PendingYouTubeHistoryBacking {
    fun readJson(): String
    fun writeJson(value: String)
}

internal class InMemoryPendingYouTubeHistoryBacking(
    initial: String = "",
) : PendingYouTubeHistoryBacking {
    @Volatile
    private var jsonText: String = initial

    override fun readJson(): String = jsonText

    override fun writeJson(value: String) {
        jsonText = value
    }
}

internal class DataStorePendingYouTubeHistoryBacking(
    private val dataStore: DataStore<Preferences>,
) : PendingYouTubeHistoryBacking {
    override fun readJson(): String =
        runBlocking {
            dataStore.data.first().also { cachedPreferences = it }[QueuedYouTubeHistoryJsonKey].orEmpty()
        }

    override fun writeJson(value: String) {
        runBlocking {
            dataStore.edit { prefs ->
                prefs[QueuedYouTubeHistoryJsonKey] = value
            }.also { cachedPreferences = it }
        }
    }
}

internal class PendingYouTubePlaybackReportStore(
    backing: PendingYouTubeHistoryBacking = InMemoryPendingYouTubeHistoryBacking(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val revision = MutableStateFlow(0L)
    val changes: StateFlow<Long> = revision.asStateFlow()
    private val _pendingCount = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> = _pendingCount.asStateFlow()
    private val lock = Any()

    @Volatile
    private var activeBacking: PendingYouTubeHistoryBacking = backing

    private var currentGeneration = 0L

    init {
        refreshPendingCountLocked()
    }

    val generation: Long
        get() = synchronized(lock) { currentGeneration }

    fun setBacking(backing: PendingYouTubeHistoryBacking) {
        synchronized(lock) {
            activeBacking = backing
            refreshPendingCountLocked()
            revision.update { it + 1L }
        }
    }

    fun all(): List<PendingYouTubePlaybackReport> = synchronized(lock) { read() }

    fun append(
        report: PendingYouTubePlaybackReport,
        ping: PendingYouTubePlaybackPing,
        expectedGeneration: Long = generation,
        replacedReportIds: Set<String> = emptySet(),
    ): Boolean =
        synchronized(lock) {
            if (expectedGeneration != currentGeneration) return@synchronized false
            val savedEntries = read()
            val entries =
                savedEntries.filterNot {
                    it.id != report.id && it.id in replacedReportIds && it.accountKey == report.accountKey
                }
            val existing = entries.firstOrNull { it.id == report.id }
            val updated =
                if (existing == null) {
                    if (entries.size >= MAX_PENDING_REPORTS || totalPings(entries) >= MAX_PENDING_PINGS) {
                        return@synchronized false
                    }
                    report.copy(pings = listOf(ping))
                } else {
                    if (ping in existing.pings) {
                        if (entries.size != savedEntries.size) write(entries)
                        return@synchronized true
                    }
                    if (totalPings(entries) >= MAX_PENDING_PINGS) return@synchronized false
                    existing.copy(pings = existing.pings + ping)
                }
            write(entries.filterNot { it.id == report.id } + updated)
            true
        }

    fun upsert(report: PendingYouTubePlaybackReport) =
        synchronized(lock) {
            val entries = read()
            if (entries.none { it.id == report.id } && entries.size >= MAX_PENDING_REPORTS) return@synchronized
            write(entries.filterNot { it.id == report.id } + report)
        }

    fun markRetry(
        id: String,
        nowMs: Long,
    ) = synchronized(lock) { write(read().map { if (it.id == id) it.nextAttempt(nowMs) else it }) }

    fun remove(
        id: String,
        expectedGeneration: Long = generation,
    ) = removeAll(setOf(id), expectedGeneration)

    fun removeAll(
        ids: Set<String>,
        expectedGeneration: Long = generation,
    ) = synchronized(lock) {
        if (ids.isNotEmpty() && expectedGeneration == currentGeneration) {
            write(read().filterNot { it.id in ids })
        }
    }

    fun removeIfEmpty(id: String) =
        synchronized(lock) {
            val entries = read()
            if (entries.any { it.id == id && it.pings.isEmpty() }) {
                write(entries.filterNot { it.id == id && it.pings.isEmpty() })
            }
        }

    fun removePing(
        id: String,
        ping: PendingYouTubePlaybackPing,
        retainEmpty: Boolean = false,
    ) = synchronized(lock) {
        val updated =
            read().mapNotNull { report ->
                if (report.id != id) return@mapNotNull report
                val pings = report.pings.toMutableList().also { it.remove(ping) }
                report.copy(pings = pings, lastAcknowledgedOffsetMs = ping.offsetMs)
                    .takeIf { pings.isNotEmpty() || retainEmpty }
            }
        write(updated)
    }

    fun clear() =
        synchronized(lock) {
            currentGeneration++
            write(emptyList())
        }

    private fun read(): List<PendingYouTubePlaybackReport> {
        val raw = activeBacking.readJson().ifBlank { "[]" }
        return runCatching {
            val elements = json.parseToJsonElement(raw).jsonArray
            val valid = elements.mapNotNull {
                runCatching { json.decodeFromJsonElement<PendingYouTubePlaybackReport>(it) }.getOrNull()
            }
            if (valid.size != elements.size) write(valid)
            valid
        }.getOrElse {
            write(emptyList())
            emptyList()
        }
    }

    private fun refreshPendingCountLocked() {
        _pendingCount.value = read().count { it.pings.isNotEmpty() }
    }

    private fun write(entries: List<PendingYouTubePlaybackReport>) {
        activeBacking.writeJson(json.encodeToString(entries))
        _pendingCount.value = entries.count { it.pings.isNotEmpty() }
        revision.update { it + 1L }
    }

    private fun totalPings(entries: List<PendingYouTubePlaybackReport>): Int = entries.sumOf { it.pings.size }

    private fun PendingYouTubePlaybackReport.nextAttempt(nowMs: Long): PendingYouTubePlaybackReport {
        val attempts = attemptCount + 1
        val backoff = (BASE_RETRY_MS * (1L shl (attempts - 1).coerceIn(0, 6))).coerceAtMost(MAX_RETRY_MS)
        return copy(attemptCount = attempts, nextAttemptAtMs = nowMs + backoff)
    }

    companion object {
        internal const val MAX_PENDING_REPORTS = 1_000
        internal const val MAX_PENDING_PINGS = 50_000
        private const val BASE_RETRY_MS = 30_000L
        private const val MAX_RETRY_MS = 60L * 60L * 1000L
    }
}
