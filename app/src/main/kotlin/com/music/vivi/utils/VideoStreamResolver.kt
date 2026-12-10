/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.music.innertube.YouTube
import com.music.innertube.models.YouTubeClient
import com.music.innertube.models.response.PlayerResponse
import com.music.vivi.constants.VideoQuality
import com.music.vivi.utils.cipher.CipherDeobfuscator
import com.music.vivi.utils.sabr.EjsNTransformSolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class ResolvedVideoStream(
    val quality: VideoQuality,
    val height: Int,
    val width: Int?,
    val fps: Int?,
    val mimeType: String,
    val url: String,
    val headers: Map<String, String>,
    val isProgressive: Boolean,
    val bitrate: Int,
) {
    val shortLabel: String
        get() = "${height}p"

    val badgeText: String?
        get() = when {
            height >= 2160 -> "4K"
            height >= 1440 -> "2K"
            height >= 720 -> "HD"
            else -> null
        }

    val isHighFrameRate: Boolean
        get() = (fps ?: 0) >= 48
}

data class ResolvedVideoStreamSet(
    val videoId: String,
    val streams: List<ResolvedVideoStream>,
    val fetchedAtMs: Long,
    val expiresInSeconds: Int,
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        val safeTtlMs = (expiresInSeconds.coerceAtLeast(120) - 60L) * 1000L
        return (nowMs - fetchedAtMs) >= safeTtlMs
    }
}

/**
 * Resolves all playable direct YouTube video streams (144p..2160p) for a video ID
 * across direct-URL InnerTube clients so the M3E video surface can play adaptive video
 * synchronized to MusicService's InnerTubeX audio pipeline and hot-swap qualities instantly.
 */
object VideoStreamResolver {
    private const val TAG = "VideoStreamResolver"
    private const val DEFAULT_EXPIRES_SECONDS = 1800

    private val VIDEO_CLIENTS: List<YouTubeClient> = listOf(
        YouTubeClient.ANDROID_VR_1_43_32,
        YouTubeClient.ANDROID_VR_1_61_48,
        YouTubeClient.IOS,
        YouTubeClient.VISIONOS,
        YouTubeClient.TVHTML5,
        YouTubeClient.WEB_REMIX,
    )

    private val streamCache = ConcurrentHashMap<String, ResolvedVideoStreamSet>()

    suspend fun resolveStreams(
        videoId: String,
        forceRefresh: Boolean = false,
    ): Result<ResolvedVideoStreamSet> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            streamCache[videoId]?.takeUnless { it.isExpired() }?.let { cached ->
                return@withContext Result.success(cached)
            }
        }

        var lastError: Throwable? = null
        var bestFallbackSet: ResolvedVideoStreamSet? = null

        for (client in VIDEO_CLIENTS) {
            try {
                val response = YouTube.player(videoId, client = client).getOrNull() ?: continue
                val streamingData = response.streamingData ?: continue
                val headers = buildHeadersForClient(client)
                val needsNTransform = client == YouTubeClient.WEB_REMIX || client == YouTubeClient.TVHTML5

                val candidates = mutableListOf<ResolvedVideoStream>()

                val adaptiveFormats = streamingData.adaptiveFormats.orEmpty()
                for (format in adaptiveFormats) {
                    if (!isPlayableVideoFormat(format)) continue
                    val resolvedUrl = resolveFormatUrl(format, videoId, needsNTransform) ?: continue
                    val height = format.height ?: parseHeightFromLabel(format.qualityLabel) ?: continue
                    candidates += ResolvedVideoStream(
                        quality = VideoQuality.fromHeight(height),
                        height = height,
                        width = format.width,
                        fps = format.fps,
                        mimeType = format.mimeType,
                        url = resolvedUrl,
                        headers = headers,
                        isProgressive = false,
                        bitrate = format.bitrate,
                    )
                }

                val progressiveFormats = streamingData.formats.orEmpty()
                for (format in progressiveFormats) {
                    if (!isPlayableVideoFormat(format)) continue
                    val resolvedUrl = resolveFormatUrl(format, videoId, needsNTransform) ?: continue
                    val height = format.height ?: parseHeightFromLabel(format.qualityLabel) ?: continue
                    candidates += ResolvedVideoStream(
                        quality = VideoQuality.fromHeight(height),
                        height = height,
                        width = format.width,
                        fps = format.fps,
                        mimeType = format.mimeType,
                        url = resolvedUrl,
                        headers = headers,
                        isProgressive = true,
                        bitrate = format.bitrate,
                    )
                }

                val deduplicated = deduplicateByQuality(candidates)
                if (deduplicated.isEmpty()) continue

                val expiresSec = streamingData.expiresInSeconds
                    .toString()
                    .toIntOrNull()
                    ?.coerceAtLeast(120)
                    ?: DEFAULT_EXPIRES_SECONDS

                val streamSet = ResolvedVideoStreamSet(
                    videoId = videoId,
                    streams = deduplicated,
                    fetchedAtMs = System.currentTimeMillis(),
                    expiresInSeconds = expiresSec,
                )

                // If this client gave us at least 720p (or multiple adaptive tiers), accept immediately;
                // otherwise retain as fallback and check the next client for higher HD/4K formats.
                val maxHeight = deduplicated.maxOfOrNull { it.height } ?: 0
                if (maxHeight >= 720 || deduplicated.any { !it.isProgressive }) {
                    streamCache[videoId] = streamSet
                    Timber.tag(TAG).d(
                        "Resolved ${deduplicated.size} video streams for $videoId via ${client.clientName} (max=${maxHeight}p)"
                    )
                    return@withContext Result.success(streamSet)
                } else if (bestFallbackSet == null || maxHeight > (bestFallbackSet.streams.maxOfOrNull { it.height } ?: 0)) {
                    bestFallbackSet = streamSet
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Timber.tag(TAG).w(e, "Video stream extraction failed for $videoId with client ${client.clientName}")
            }
        }

        bestFallbackSet?.let { fallback ->
            streamCache[videoId] = fallback
            return@withContext Result.success(fallback)
        }

        Result.failure(lastError ?: IllegalStateException("No playable video streams available for $videoId"))
    }

    fun selectStream(
        streamSet: ResolvedVideoStreamSet,
        preference: VideoQuality,
        isWifi: Boolean,
    ): ResolvedVideoStream? {
        val streams = streamSet.streams
        if (streams.isEmpty()) return null

        val targetHeight = preference.height ?: if (isWifi) 1080 else 480
        // Exact tier match first
        streams.firstOrNull { it.quality == preference && preference != VideoQuality.AUTO }?.let { return it }
        // Highest stream at or below target height
        streams.filter { it.height <= targetHeight }.maxByOrNull { it.height }?.let { return it }
        // Otherwise closest available above target height
        return streams.minByOrNull { abs(it.height - targetHeight) }
    }

    fun isOnWifi(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return !cm.isActiveNetworkMetered
        val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return !cm.isActiveNetworkMetered
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            !cm.isActiveNetworkMetered
    }

    fun invalidate(videoId: String) {
        streamCache.remove(videoId)
    }

    fun clearCache() {
        streamCache.clear()
    }

    private fun isPlayableVideoFormat(format: PlayerResponse.StreamingData.Format): Boolean {
        val mime = format.mimeType
        if (!mime.startsWith("video/", ignoreCase = true)) return false
        // Skip stereoscopic / 3D / exotic unsupported container formats if present
        return mime.contains("mp4", ignoreCase = true) || mime.contains("webm", ignoreCase = true)
    }

    private suspend fun resolveFormatUrl(
        format: PlayerResponse.StreamingData.Format,
        videoId: String,
        needsNTransform: Boolean,
    ): String? {
        val directUrl = format.url?.takeIf { it.isNotBlank() }
        if (directUrl != null) {
            return if (needsNTransform && directUrl.contains("n=")) {
                runCatching { EjsNTransformSolver.transformNParamInUrl(directUrl) }.getOrDefault(directUrl)
            } else {
                directUrl
            }
        }

        val cipher = format.signatureCipher?.takeIf { it.isNotBlank() }
            ?: format.cipher?.takeIf { it.isNotBlank() }
            ?: return null

        val deciphered = runCatching {
            CipherDeobfuscator.deobfuscateStreamUrl(cipher, videoId)
        }.getOrNull() ?: return null

        return if (deciphered.contains("n=")) {
            runCatching { EjsNTransformSolver.transformNParamInUrl(deciphered) }.getOrDefault(deciphered)
        } else {
            deciphered
        }
    }

    private fun deduplicateByQuality(streams: List<ResolvedVideoStream>): List<ResolvedVideoStream> {
        return streams
            .groupBy { it.quality }
            .values
            .mapNotNull { group -> group.maxByOrNull { streamPreferenceScore(it) } }
            .sortedByDescending { it.height }
    }

    private fun streamPreferenceScore(stream: ResolvedVideoStream): Int {
        var score = 0
        val mimeLower = stream.mimeType.lowercase()
        // Strongly prefer hardware-accelerated H.264/MP4 and VP9 over AV1 for smooth mobile playback
        score += when {
            mimeLower.contains("avc1") || (mimeLower.contains("mp4") && !mimeLower.contains("av01")) -> 400
            mimeLower.contains("vp9") || mimeLower.contains("vp09") -> 300
            mimeLower.contains("av01") -> 150
            else -> 100
        }
        // Prefer adaptive video-only over muxed progressive when resolution is identical
        if (!stream.isProgressive) score += 80
        // Prefer 60fps when available
        score += (stream.fps ?: 30).coerceAtMost(60)
        // Mild bitrate tie-breaker
        score += (stream.bitrate / 500_000).coerceAtMost(30)
        return score
    }

    private fun buildHeadersForClient(client: YouTubeClient): Map<String, String> = buildMap {
        put("User-Agent", client.userAgent)
        if (client == YouTubeClient.WEB_REMIX) {
            put("Origin", YouTubeClient.ORIGIN_YOUTUBE_MUSIC)
            put("Referer", YouTubeClient.REFERER_YOUTUBE_MUSIC)
        }
    }

    private fun parseHeightFromLabel(label: String?): Int? {
        if (label.isNullOrBlank()) return null
        val match = Regex("""(\d{3,4})p""").find(label) ?: return null
        return match.groupValues[1].toIntOrNull()
    }
}
