/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.innertube.utils

import com.music.innertube.models.BrowseEndpoint
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

data class TimedLyricLine(
    val text: String,
    val startMs: Long,
    val endMs: Long,
)

/**
 * Extracts timed and plain lyrics metadata from raw InnerTube JSON responses so
 * schema shifts in nested YouTube Music renderers do not silently drop synced lyrics.
 */
object YouTubeLyricsExtractor {

    fun extractLyricsBrowseEndpoint(nextResponse: JsonObject): BrowseEndpoint? {
        val tabs = nextResponse["contents"]
            ?.jsonObject
            ?.get("singleColumnMusicWatchNextResultsRenderer")
            ?.jsonObject
            ?.get("tabbedRenderer")
            ?.jsonObject
            ?.get("watchNextTabbedResultsRenderer")
            ?.jsonObject
            ?.get("tabs")
            ?.jsonArray

        tabs?.forEach { tab ->
            val tabRenderer = (tab as? JsonObject)?.get("tabRenderer") as? JsonObject ?: return@forEach
            val endpoint = tabRenderer["endpoint"] as? JsonObject
            val browseEndpoint = endpoint?.get("browseEndpoint") as? JsonObject ?: return@forEach
            val browseId = browseEndpoint["browseId"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            val title = tabRenderer["title"]?.jsonPrimitive?.contentOrNull
            if (browseId.startsWith("MPLYt") || title.equals("Lyrics", ignoreCase = true)) {
                val params = browseEndpoint["params"]?.jsonPrimitive?.contentOrNull
                return BrowseEndpoint(browseId = browseId, params = params)
            }
        }

        return findLyricsBrowseEndpoint(nextResponse)
    }

    private fun findLyricsBrowseEndpoint(element: JsonElement): BrowseEndpoint? {
        when (element) {
            is JsonObject -> {
                val browseId = element["browseId"]?.jsonPrimitive?.contentOrNull
                if (browseId != null && browseId.startsWith("MPLYt")) {
                    val params = element["params"]?.jsonPrimitive?.contentOrNull
                    return BrowseEndpoint(browseId = browseId, params = params)
                }
                for (child in element.values) {
                    val found = findLyricsBrowseEndpoint(child)
                    if (found != null) return found
                }
            }

            is JsonArray -> {
                for (child in element) {
                    val found = findLyricsBrowseEndpoint(child)
                    if (found != null) return found
                }
            }

            else -> Unit
        }
        return null
    }

    fun extractTimedLyrics(browseResponse: JsonObject): List<TimedLyricLine> {
        val timedLyricsArray = findTimedLyricsArray(browseResponse)
        if (timedLyricsArray != null) {
            val lines = mutableListOf<TimedLyricLine>()
            for (element in timedLyricsArray) {
                val obj = (element as? JsonObject) ?: continue
                val text = obj["lyricLine"]?.jsonPrimitive?.contentOrNull ?: continue
                val cueRange = obj["cueRange"] as? JsonObject
                val startMs = cueRange?.get("startTimeMilliseconds")?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
                val endMs = cueRange?.get("endTimeMilliseconds")?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
                lines.add(TimedLyricLine(text = text, startMs = startMs, endMs = endMs))
            }
            if (lines.isNotEmpty()) return lines
        }

        val lines = mutableListOf<TimedLyricLine>()
        collectTimedLyricLines(browseResponse, lines)
        return lines
    }

    private fun findTimedLyricsArray(element: JsonElement): JsonArray? {
        when (element) {
            is JsonObject -> {
                (element["timedLyricsData"] as? JsonArray)?.let { return it }
                for (child in element.values) {
                    val found = findTimedLyricsArray(child)
                    if (found != null) return found
                }
            }

            is JsonArray -> {
                for (child in element) {
                    val found = findTimedLyricsArray(child)
                    if (found != null) return found
                }
            }

            else -> Unit
        }
        return null
    }

    private fun collectTimedLyricLines(
        element: JsonElement,
        result: MutableList<TimedLyricLine>,
    ) {
        when (element) {
            is JsonObject -> {
                val text = element["lyricLine"]?.jsonPrimitive?.contentOrNull
                val cueRange = element["cueRange"] as? JsonObject
                if (text != null && cueRange != null) {
                    val startMs = cueRange["startTimeMilliseconds"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
                    val endMs = cueRange["endTimeMilliseconds"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
                    result.add(TimedLyricLine(text = text, startMs = startMs, endMs = endMs))
                }
                for (child in element.values) {
                    collectTimedLyricLines(child, result)
                }
            }

            is JsonArray -> {
                for (child in element) {
                    collectTimedLyricLines(child, result)
                }
            }

            else -> Unit
        }
    }

    fun formatTimedLyricsAsLrc(lines: List<TimedLyricLine>): String? {
        if (lines.none { it.startMs > 0L || it.endMs > 0L }) return null
        val formatted = lines
            .filter { it.text.isNotBlank() }
            .joinToString("\n") { line ->
                val ms = line.startMs.coerceAtLeast(0L)
                val minutes = ms / 60_000L
                val seconds = (ms % 60_000L) / 1_000L
                val millis = ms % 1_000L
                String.format(Locale.ROOT, "[%02d:%02d.%03d] %s", minutes, seconds, millis, line.text.trim())
            }
        return formatted.takeIf { it.isNotBlank() }
    }

    fun extractLyricsText(browseResponse: JsonObject): String? {
        val description = browseResponse["contents"]
            ?.let { it as? JsonObject }
            ?.get("sectionListRenderer")
            ?.let { it as? JsonObject }
            ?.get("contents")
            ?.let { it as? JsonArray }
            ?.getOrNull(0)
            ?.let { it as? JsonObject }
            ?.get("musicDescriptionShelfRenderer")
            ?.let { it as? JsonObject }
            ?.get("description")
            ?.let { it as? JsonObject }
            ?.get("runs")
            ?.let { it as? JsonArray }
            ?.joinToString("") { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty() }
        if (!description.isNullOrBlank()) return description

        return findDescriptionRunsText(browseResponse)
    }

    private fun findDescriptionRunsText(element: JsonElement): String? {
        when (element) {
            is JsonObject -> {
                val shelf = element["musicDescriptionShelfRenderer"] as? JsonObject
                val runs = (shelf?.get("description") as? JsonObject)?.get("runs") as? JsonArray
                if (runs != null) {
                    val text = runs.joinToString("") { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty() }
                    if (text.isNotBlank()) return text
                }
                for (child in element.values) {
                    val found = findDescriptionRunsText(child)
                    if (found != null) return found
                }
            }

            is JsonArray -> {
                for (child in element) {
                    val found = findDescriptionRunsText(child)
                    if (found != null) return found
                }
            }

            else -> Unit
        }
        return null
    }
}
