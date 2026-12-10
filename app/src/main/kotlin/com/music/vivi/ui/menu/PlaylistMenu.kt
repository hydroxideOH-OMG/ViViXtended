/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.menu

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.music.innertube.YouTube
import com.music.innertube.utils.parseCookieString
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalDownloadUtil
import com.music.vivi.LocalListenTogetherManager
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.InnerTubeCookieKey
import com.music.vivi.db.entities.Playlist
import com.music.vivi.db.entities.PlaylistSong
import com.music.vivi.db.entities.PlaylistSongMap
import com.music.vivi.db.entities.Song
import com.music.vivi.db.entities.SpeedDialItem
import com.music.vivi.extensions.toMediaItem
import com.music.vivi.playback.ExoDownloadService
import com.music.vivi.playback.queues.ListQueue
import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.ui.component.DefaultDialog
import com.music.vivi.ui.component.EditPlaylistDialog
import com.music.vivi.ui.component.ExpressiveDownloadProgressIcon
import com.music.vivi.ui.component.ExpressiveMenuHeaderActionButton
import com.music.vivi.ui.component.ExpressiveMenuHeaderCard
import com.music.vivi.ui.component.ExpressiveMenuSectionLabel
import com.music.vivi.ui.component.ExpressiveQuickAction
import com.music.vivi.ui.component.ExpressiveQuickActionRow
import com.music.vivi.ui.component.Material3MenuGroup
import com.music.vivi.ui.component.Material3MenuItemData
import com.music.vivi.ui.component.TextFieldDialog
import com.music.vivi.utils.PlaylistExporter
import com.music.vivi.utils.getExportFileUri
import com.music.vivi.utils.rememberPreference
import com.music.vivi.utils.saveToPublicDocuments
import com.music.vivi.utils.updatePlaylistMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlaylistMenu(
    playlist: Playlist,
    coroutineScope: CoroutineScope,
    onDismiss: () -> Unit,
    autoPlaylist: Boolean? = false,
    downloadPlaylist: Boolean? = false,
    songList: List<Song>? = emptyList(),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val listenTogetherManager = LocalListenTogetherManager.current
    val isGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost
    val dbPlaylist by database.playlist(playlist.id).collectAsState(initial = playlist)
    var songs by remember {
        mutableStateOf(emptyList<Song>())
    }

    val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")

    val isSignedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }
    var isSyncing by remember { mutableStateOf(false) }
    var syncedCount by remember { mutableIntStateOf(0) }
    var isSyncComplete by remember { mutableStateOf(false) }

    var showExportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (autoPlaylist == false) {
            database.playlistSongs(playlist.id).collect {
                songs = it.map(PlaylistSong::song)
            }
        } else {
            if (songList != null) {
                songs = songList
            }
        }
    }

    var downloadState by remember {
        mutableIntStateOf(Download.STATE_STOPPED)
    }

    val editable: Boolean = playlist.playlist.isEditable == true

    val isPinned by database.speedDialDao.isPinned(playlist.id).collectAsState(initial = false)

    LaunchedEffect(songs) {
        if (songs.isEmpty()) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (songs.all { downloads[it.id]?.state == Download.STATE_COMPLETED }) {
                    Download.STATE_COMPLETED
                } else if (songs.all {
                        downloads[it.id]?.state == Download.STATE_QUEUED ||
                                downloads[it.id]?.state == Download.STATE_DOWNLOADING ||
                                downloads[it.id]?.state == Download.STATE_COMPLETED
                    }
                ) {
                    Download.STATE_DOWNLOADING
                } else {
                    Download.STATE_STOPPED
                }
        }
    }

    var showEditDialog by remember {
        mutableStateOf(false)
    }

    if (showEditDialog) {
        EditPlaylistDialog(
            initialName = playlist.playlist.name,
            initialDescription = playlist.playlist.description,
            onConfirm = { name, description ->
                onDismiss()
                coroutineScope.launch(Dispatchers.IO) {
                    val result = updatePlaylistMetadata(
                        database = database,
                        playlistEntity = playlist.playlist,
                        newName = name,
                        newDescription = description,
                    )
                    if (result.isFailure) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.playlist_update_failed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
            },
            onDismiss = { showEditDialog = false },
        )
    }

    var showRemoveDownloadDialog by remember {
        mutableStateOf(false)
    }

    if (showRemoveDownloadDialog) {
        DefaultDialog(
            onDismiss = { showRemoveDownloadDialog = false },
            content = {
                Text(
                    text = stringResource(
                        R.string.remove_download_playlist_confirm,
                        playlist.playlist.name
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            },
            buttons = {
                TextButton(
                    onClick = {
                        showRemoveDownloadDialog = false
                    },
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }

                TextButton(
                    onClick = {
                        showRemoveDownloadDialog = false
                        songs.forEach { song ->
                            DownloadService.sendRemoveDownload(
                                context,
                                ExoDownloadService::class.java,
                                song.id,
                                false,
                            )
                        }
                    },
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            },
        )
    }

    var showDeletePlaylistDialog by remember {
        mutableStateOf(false)
    }

    if (showDeletePlaylistDialog) {
        DefaultDialog(
            onDismiss = { showDeletePlaylistDialog = false },
            content = {
                Text(
                    text = stringResource(R.string.delete_playlist_confirm, playlist.playlist.name),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            },
            buttons = {
                TextButton(
                    onClick = {
                        showDeletePlaylistDialog = false
                    }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }

                TextButton(
                    onClick = {
                        showDeletePlaylistDialog = false
                        onDismiss()
                        database.transaction {
                            // First toggle the like using the same logic as the like button
                            if (playlist.playlist.bookmarkedAt != null) {
                                // Using the same toggleLike() method that's used in the like button
                                update(playlist.playlist.toggleLike())
                            }
                            // Then delete the playlist
                            delete(playlist.playlist)
                        }

                        coroutineScope.launch(Dispatchers.IO) {
                            playlist.playlist.browseId?.let { YouTube.deletePlaylist(it) }
                        }
                    }
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            }
        )
    }

    val isBookmarked = dbPlaylist?.playlist?.bookmarkedAt != null
    val resolvedSongCount = if (songs.isNotEmpty()) songs.size else playlist.songCount
    val currentBrowseId = dbPlaylist?.playlist?.browseId ?: playlist.playlist.browseId

    val playbackItems = buildList {
        if (!isGuest) {
            playlist.playlist.browseId?.let { browseId ->
                add(
                    Material3MenuItemData(
                        title = { Text(text = stringResource(R.string.start_radio)) },
                        description = { Text(text = stringResource(R.string.start_radio_desc)) },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.radio),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                YouTube.playlist(browseId).getOrNull()?.playlist?.let { playlistItem ->
                                    playlistItem.radioEndpoint?.let { radioEndpoint ->
                                        withContext(Dispatchers.Main) {
                                            playerConnection.playQueue(YouTubeQueue(radioEndpoint))
                                        }
                                    }
                                }
                            }
                            onDismiss()
                        }
                    )
                )
            }
            add(
                Material3MenuItemData(
                    title = { Text(text = stringResource(R.string.play_next)) },
                    description = { Text(text = stringResource(R.string.play_next_desc)) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.playlist_play),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        coroutineScope.launch {
                            playerConnection.playNext(songs.map { it.toMediaItem() })
                        }
                        onDismiss()
                    }
                )
            )
            add(
                Material3MenuItemData(
                    title = { Text(text = stringResource(R.string.add_to_queue)) },
                    description = { Text(text = stringResource(R.string.add_to_queue_desc)) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.queue_music),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        onDismiss()
                        playerConnection.addToQueue(songs.map { it.toMediaItem() })
                    }
                )
            )
        }
    }

    val libraryItems = buildList {
        add(
            Material3MenuItemData(
                title = {
                    Text(
                        text = stringResource(
                            if (isPinned) R.string.unpin_from_speed_dial else R.string.pin_to_speed_dial
                        )
                    )
                },
                icon = {
                    Icon(
                        painter = painterResource(if (isPinned) R.drawable.remove else R.drawable.add),
                        contentDescription = null,
                    )
                },
                isSelected = isPinned,
                onClick = {
                    coroutineScope.launch(Dispatchers.IO) {
                        if (isPinned) {
                            database.speedDialDao.delete(playlist.id)
                        } else {
                            database.speedDialDao.insert(
                                SpeedDialItem(
                                    id = playlist.id,
                                    title = playlist.playlist.name,
                                    subtitle = null,
                                    thumbnailUrl = playlist.thumbnails.firstOrNull(),
                                    type = "LOCAL_PLAYLIST"
                                )
                            )
                        }
                    }
                    onDismiss()
                }
            )
        )

        if (downloadPlaylist != true) {
            add(
                when (downloadState) {
                    Download.STATE_COMPLETED -> {
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.remove_download)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.offline),
                                    contentDescription = null
                                )
                            },
                            isSelected = true,
                            onClick = {
                                showRemoveDownloadDialog = true
                            }
                        )
                    }
                    Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> {
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.downloading)) },
                            icon = {
                                ExpressiveDownloadProgressIcon()
                            },
                            isSelected = true,
                            onClick = {
                                showRemoveDownloadDialog = true
                            }
                        )
                    }
                    else -> {
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.action_download)) },
                            description = { Text(text = stringResource(R.string.download_desc)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.download),
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                songs.forEach { song ->
                                    val downloadRequest =
                                        DownloadRequest
                                            .Builder(song.id, song.id.toUri())
                                            .setCustomCacheKey(song.id)
                                            .setData(song.song.title.toByteArray())
                                            .build()
                                    DownloadService.sendAddDownload(
                                        context,
                                        ExoDownloadService::class.java,
                                        downloadRequest,
                                        false,
                                    )
                                }
                            }
                        )
                    }
                }
            )
        }

        if (currentBrowseId == null && isSignedIn && !isGuest) {
            add(
                Material3MenuItemData(
                    title = { Text(text = stringResource(R.string.sync_playlist)) },
                    description = { Text(text = stringResource(R.string.sync_playlist_desc)) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.sync),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        isSyncing = true
                        syncedCount = 0
                        isSyncComplete = false
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                var browseId: String? = null
                                var attempt = 0
                                val maxAttempts = 3
                                while (attempt < maxAttempts) {
                                    try {
                                        browseId = YouTube.createPlaylist(playlist.playlist.name)
                                        if (browseId != null) break
                                    } catch (e: Exception) {
                                        attempt++
                                        if (attempt >= maxAttempts) throw e
                                        kotlinx.coroutines.delay(1000)
                                    }
                                }
                                if (browseId != null) {
                                    database.query {
                                        update(playlist.playlist.copy(browseId = browseId))
                                    }
                                    var successCount = 0
                                    songs.forEachIndexed { index, song ->
                                        val result = YouTube.addToPlaylist(browseId, song.id)
                                        if (result.isSuccess) {
                                            successCount++
                                        } else {
                                            result.exceptionOrNull()?.printStackTrace()
                                        }
                                        withContext(Dispatchers.Main) {
                                            syncedCount = index + 1
                                        }
                                        kotlinx.coroutines.delay(200)
                                    }
                                    withContext(Dispatchers.Main) {
                                        if (successCount == songs.size) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.sync_completed_success, songs.size),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.sync_completed_partial, successCount, songs.size),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                        isSyncComplete = true
                                    }
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, e.message ?: "Failed to sync", Toast.LENGTH_SHORT).show()
                                    isSyncing = false
                                }
                            }
                        }
                    }
                )
            )
        }
    }

    val manageItems = buildList {
        if (editable && autoPlaylist != true && !isGuest) {
            add(
                Material3MenuItemData(
                    title = { Text(text = stringResource(R.string.edit)) },
                    description = { Text(text = stringResource(R.string.edit_desc)) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.edit),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showEditDialog = true
                    }
                )
            )
        }
        add(
            Material3MenuItemData(
                title = { Text(text = stringResource(R.string.export_playlist)) },
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.share),
                        contentDescription = null,
                    )
                },
                onClick = { showExportDialog = true },
            )
        )
        playlist.playlist.shareLink?.let { shareLink ->
            add(
                Material3MenuItemData(
                    title = { Text(text = stringResource(R.string.share)) },
                    description = { Text(text = stringResource(R.string.share_desc)) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.share),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        val intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareLink)
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                        onDismiss()
                    }
                )
            )
        }
        if (autoPlaylist != true && !isGuest) {
            add(
                Material3MenuItemData(
                    title = {
                        Text(
                            text = stringResource(R.string.delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    description = { Text(text = stringResource(R.string.delete_desc)) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.delete),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    onClick = {
                        showDeletePlaylistDialog = true
                    }
                )
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 0.dp,
            top = 0.dp,
            end = 0.dp,
            bottom = 16.dp + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding(),
        ),
    ) {
        item {
            ExpressiveMenuHeaderCard(
                artworkUrl = playlist.thumbnails.firstOrNull(),
                title = playlist.playlist.name,
                subtitle = if (resolvedSongCount > 0) {
                    pluralStringResource(R.plurals.n_song, resolvedSongCount, resolvedSongCount)
                } else null,
                placeholderIcon = R.drawable.queue_music,
                trailingContent = if (playlist.playlist.isEditable != true) {
                    {
                        ExpressiveMenuHeaderActionButton(
                            icon = if (isBookmarked) R.drawable.favorite else R.drawable.favorite_border,
                            contentDescription = stringResource(if (isBookmarked) R.string.liked else R.string.like),
                            active = isBookmarked,
                            activeContainerColor = MaterialTheme.colorScheme.errorContainer,
                            activeContentColor = MaterialTheme.colorScheme.error,
                            onClick = {
                                database.query {
                                    dbPlaylist?.playlist?.toggleLike()?.let { update(it) }
                                }
                            },
                        )
                    }
                } else null,
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        item {
            ExpressiveQuickActionRow(
                actions = buildList {
                    if (!isGuest) {
                        add(
                            ExpressiveQuickAction(
                                icon = R.drawable.play,
                                label = stringResource(R.string.play),
                                highlighted = true,
                                onClick = {
                                    onDismiss()
                                    if (songs.isNotEmpty()) {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = playlist.playlist.name,
                                                items = songs.map(Song::toMediaItem)
                                            )
                                        )
                                    }
                                }
                            )
                        )
                        add(
                            ExpressiveQuickAction(
                                icon = R.drawable.shuffle,
                                label = stringResource(R.string.shuffle),
                                onClick = {
                                    onDismiss()
                                    if (songs.isNotEmpty()) {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = playlist.playlist.name,
                                                items = songs.shuffled().map(Song::toMediaItem)
                                            )
                                        )
                                    }
                                }
                            )
                        )
                    }
                    add(
                        ExpressiveQuickAction(
                            icon = R.drawable.share,
                            label = stringResource(R.string.share),
                            onClick = {
                                onDismiss()
                                val intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/playlist?list=${dbPlaylist?.playlist?.browseId}")
                                }
                                context.startActivity(Intent.createChooser(intent, null))
                            }
                        )
                    )
                }
            )
        }

        if (playbackItems.isNotEmpty()) {
            item {
                ExpressiveMenuSectionLabel(text = stringResource(R.string.menu_section_playback))
                Material3MenuGroup(
                    expressive = true,
                    items = playbackItems,
                )
            }
        }

        if (libraryItems.isNotEmpty()) {
            item {
                ExpressiveMenuSectionLabel(text = stringResource(R.string.menu_section_library))
                Material3MenuGroup(
                    expressive = true,
                    items = libraryItems,
                )
            }
        }

        if (manageItems.isNotEmpty()) {
            item {
                ExpressiveMenuSectionLabel(text = stringResource(R.string.menu_section_manage))
                Material3MenuGroup(
                    expressive = true,
                    items = manageItems,
                )
            }
        }
    }

    val exportPlaylistStr = stringResource(R.string.export_playlist)

    if (showExportDialog) {
        ExportDialog(
            onDismiss = { showExportDialog = false },
            onShare = { format ->
                val playlistSongs =
                    songs.map { s ->
                        PlaylistSong(
                            map =
                                PlaylistSongMap(
                                    songId = s.id,
                                    playlistId = playlist.id,
                                    position = 0,
                                ),
                            song = s,
                        )
                    }
                val result =
                    when (format) {
                        "csv" -> PlaylistExporter.exportPlaylistAsCSV(context, playlist.playlist.name, playlistSongs)
                        "m3u" -> PlaylistExporter.exportPlaylistAsM3U(context, playlist.playlist.name, playlistSongs)
                        else -> Result.failure(IllegalArgumentException("Unknown format"))
                    }
                result
                    .onSuccess { file ->
                        val uri = getExportFileUri(context, file)
                        val mimeType = if (format == "csv") "text/csv" else "audio/x-mpegurl"
                        val shareIntent =
                            Intent(Intent.ACTION_SEND).apply {
                                type = mimeType
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        context.startActivity(Intent.createChooser(shareIntent, exportPlaylistStr))
                    }.onFailure {
                        Toast.makeText(context, R.string.export_failed, Toast.LENGTH_SHORT).show()
                    }
                showExportDialog = false
            },
            onSave = { format ->
                val playlistSongs =
                    songs.map { s ->
                        PlaylistSong(
                            map =
                                PlaylistSongMap(
                                    songId = s.id,
                                    playlistId = playlist.id,
                                    position = 0,
                                ),
                            song = s,
                        )
                    }
                val export =
                    when (format) {
                        "csv" -> PlaylistExporter.exportPlaylistAsCSV(context, playlist.playlist.name, playlistSongs)
                        "m3u" -> PlaylistExporter.exportPlaylistAsM3U(context, playlist.playlist.name, playlistSongs)
                        else -> Result.failure(IllegalArgumentException("Unknown format"))
                    }
                export
                    .onSuccess { file ->
                        val mimeType = if (format == "csv") "text/csv" else "audio/x-mpegurl"
                        val save = saveToPublicDocuments(context, file, mimeType)
                        save
                            .onSuccess { Toast.makeText(context, R.string.export_success, Toast.LENGTH_SHORT).show() }
                            .onFailure { Toast.makeText(context, R.string.export_failed, Toast.LENGTH_SHORT).show() }
                    }.onFailure {
                        Toast.makeText(context, R.string.export_failed, Toast.LENGTH_SHORT).show()
                    }
                showExportDialog = false
            },
        )
    }

    if (isSyncing) {
        DefaultDialog(
            onDismiss = {
                if (isSyncComplete) {
                    isSyncing = false
                    isSyncComplete = false
                    onDismiss()
                }
            },
            buttons = {
                if (isSyncComplete) {
                    TextButton(
                        onClick = {
                            isSyncing = false
                            isSyncComplete = false
                            onDismiss()
                        }
                    ) {
                        Text(text = stringResource(android.R.string.ok))
                    }
                }
            }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                if (isSyncComplete) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(100.dp)
                    ) {
                        CircularWavyProgressIndicator(
                            progress = { 1f },
                            modifier = Modifier.size(80.dp)
                        )
                        Icon(
                            painter = painterResource(R.drawable.check),
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(R.string.playlist_uploaded),
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else {
                    val progressValue = if (songs.isEmpty()) 0f else syncedCount.toFloat() / songs.size
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(100.dp)
                    ) {
                        CircularWavyProgressIndicator(
                            progress = { progressValue },
                            modifier = Modifier.size(80.dp)
                        )
                        Text(
                            text = "${(progressValue * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = if (songs.isEmpty()) {
                            stringResource(R.string.please_wait)
                        } else {
                            stringResource(R.string.syncing_progress, syncedCount, songs.size)
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}
