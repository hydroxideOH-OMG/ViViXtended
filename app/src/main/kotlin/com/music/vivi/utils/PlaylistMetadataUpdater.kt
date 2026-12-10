/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.utils

import com.music.innertube.YouTube
import com.music.vivi.db.MusicDatabase
import com.music.vivi.db.entities.PlaylistEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

/**
 * Updates a playlist's display title and description locally in Room and remotely on YouTube Music
 * when the playlist is linked via [PlaylistEntity.browseId].
 */
suspend fun updatePlaylistMetadata(
    database: MusicDatabase,
    playlistEntity: PlaylistEntity,
    newName: String,
    newDescription: String?,
): Result<Unit> = withContext(Dispatchers.IO) {
    try {
        val normalizedName = newName.trim()
        require(normalizedName.isNotEmpty()) { "Playlist name cannot be empty" }
        val normalizedDescription = newDescription?.trim()?.takeIf { it.isNotEmpty() }

        val browseId = playlistEntity.browseId
        var latestEntity = playlistEntity

        if (browseId != null) {
            if (normalizedName != playlistEntity.name.trim()) {
                YouTube.renamePlaylist(browseId, normalizedName).getOrThrow()
                latestEntity = latestEntity.copy(
                    name = normalizedName,
                    lastUpdateTime = LocalDateTime.now(),
                )
                database.update(latestEntity)
            }
            val currentDescNormalized = playlistEntity.description.orEmpty().trim()
            if ((normalizedDescription ?: "") != currentDescNormalized) {
                YouTube.setPlaylistDescription(browseId, normalizedDescription.orEmpty()).getOrThrow()
            }
        }

        database.update(
            latestEntity.copy(
                name = normalizedName,
                description = normalizedDescription,
                lastUpdateTime = LocalDateTime.now(),
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
