/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.playlist

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEachReversed
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.HideExplicitKey
import com.music.vivi.db.entities.Playlist
import com.music.vivi.db.entities.PlaylistEntity
import com.music.vivi.db.entities.PlaylistSongMap
import com.music.vivi.models.toMediaMetadata
import com.music.vivi.playback.queues.YouTubePlaylistQueue
import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.ui.component.EditPlaylistDialog
import com.music.vivi.ui.component.ExpressiveAboutCard
import com.music.vivi.ui.component.ExpressiveAuthorChip
import com.music.vivi.ui.component.ExpressiveBleedHero
import com.music.vivi.ui.component.ExpressiveCollapsingTopBar
import com.music.vivi.ui.component.ExpressiveMetadataChip
import com.music.vivi.ui.component.ExpressivePlayShuffleSplitBar
import com.music.vivi.ui.component.ExpressiveTopBarActionButton
import com.music.vivi.ui.component.LocalMenuState
import com.music.vivi.ui.component.NavigationTitle
import com.music.vivi.ui.component.YouTubeGridItem
import com.music.vivi.ui.component.YouTubeListItem
import com.music.vivi.ui.menu.YouTubeAlbumMenu
import com.music.vivi.ui.menu.YouTubeArtistMenu
import com.music.vivi.ui.menu.YouTubePlaylistMenu
import com.music.vivi.ui.menu.YouTubeSelectionSongMenu
import com.music.vivi.ui.menu.YouTubeSongMenu
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.utils.listItemShape
import com.music.vivi.utils.rememberPreference
import com.music.vivi.viewmodels.OnlinePlaylistViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnlinePlaylistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: OnlinePlaylistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val coroutineScope = rememberCoroutineScope()

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val playlist by viewModel.playlist.collectAsState()
    val songs by viewModel.playlistSongs.collectAsState()
    val dbPlaylist by viewModel.dbPlaylist.collectAsState()
    val relatedItems by viewModel.relatedItems.collectAsState()
    val relatedTitle by viewModel.relatedTitle.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val error by viewModel.error.collectAsState()

    val hideExplicit by rememberPreference(key = HideExplicitKey, defaultValue = false)

    val lazyListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    var isSearching by rememberSaveable { mutableStateOf(false) }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }

    if (showEditDialog) {
        playlist?.let { currentPlaylist ->
            EditPlaylistDialog(
                initialName = currentPlaylist.title,
                initialDescription = currentPlaylist.description,
                onConfirm = { name, description ->
                    viewModel.updatePlaylistMetadata(name, description) { result ->
                        if (result.isFailure) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.playlist_update_failed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                onDismiss = { showEditDialog = false },
            )
        }
    }

    val filteredSongs = remember(songs, query) {
        if (query.text.isEmpty()) songs.mapIndexed { i, s -> i to s }
        else songs.mapIndexed { i, s -> i to s }.filter {
            it.second.title.contains(query.text, true) ||
                    it.second.artists.fastAny { a -> a.name.contains(query.text, true) }
        }
    }

    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection = rememberSaveable(
        saver = listSaver<MutableList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf() }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isSearching) { if (isSearching) focusRequester.requestFocus() }

    LaunchedEffect(filteredSongs) {
        selection.fastForEachReversed { songId ->
            if (filteredSongs.find { it.second.id == songId } == null) {
                selection.remove(songId)
            }
        }
    }

    val isScrolledPastHero by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 0
        }
    }

    val hasBleedHero = playlist != null && songs.isNotEmpty() && !isSearching

    if (isSearching) {
        BackHandler {
            isSearching = false
            query = TextFieldValue()
        }
    } else if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = if (hasBleedHero) {
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    .union(WindowInsets.ime)
                    .asPaddingValues()
            } else {
                LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime).asPaddingValues()
            },
        ) {
            if (playlist == null || songs.isEmpty()) {
                if (isLoading) {
                    item(key = "loading_placeholder") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ContainedLoadingIndicator()
                        }
                    }
                }
            } else {
                playlist?.let { playlist ->
                    if (!isSearching) {
                        item(key = "playlist_header") {
                            OnlinePlaylistHeader(
                                playlist = playlist,
                                songs = songs,
                                dbPlaylist = dbPlaylist,
                                lazyListState = lazyListState,
                                navController = navController,
                                coroutineScope = coroutineScope,
                                continuation = viewModel.continuation,
                                onEdit = if (playlist.isEditable && playlist.id != "LM") {
                                    { showEditDialog = true }
                                } else null,
                            )
                        }
                    }

                    itemsIndexed(filteredSongs) { index, (_, songItem) ->
                        val onCheckedChange: (Boolean) -> Unit = {
                            if (it) {
                                selection.add(songItem.id)
                            } else {
                                selection.remove(songItem.id)
                            }
                        }

                        YouTubeListItem(
                            item = songItem,
                            isActive = mediaMetadata?.id == songItem.id,
                            isPlaying = isPlaying,
                            isSelected = inSelectMode && songItem.id in selection,
                            shape = listItemShape(index, filteredSongs.size),
                            modifier = Modifier
                                .combinedClickable(
                                    enabled = !hideExplicit || !songItem.explicit,
                                    onClick = {
                                        if (inSelectMode) {
                                            onCheckedChange(songItem.id !in selection)
                                        } else if (songItem.id == mediaMetadata?.id) {
                                            playerConnection.togglePlayPause()
                                        } else {
                                            val isRadio = playlist.id.startsWith("RD") || playlist.id.startsWith("VLRD") 
                                            val queue = if (isRadio) {
                                                YouTubeQueue(
                                                    endpoint = WatchEndpoint(
                                                        videoId = songItem.id,
                                                        playlistId = playlist.id
                                                    ),
                                                    preloadItem = songItem.toMediaMetadata()
                                                )
                                            } else {
                                                YouTubePlaylistQueue(
                                                    playlistId = playlist.id,
                                                    playlistTitle = playlist.title,
                                                    initialSongs = filteredSongs.map { it.second },
                                                    initialContinuation = viewModel.continuation,
                                                    startIndex = index
                                                )
                                            }
                                            playerConnection.playQueue(queue)
                                        }
                                    },
                                    onLongClick = {
                                        if (!inSelectMode) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            inSelectMode = true
                                            onCheckedChange(true)
                                        }
                                    }
                                )
                                .animateItem(),
                            trailingContent = {
                                if (inSelectMode) {
                                    Checkbox(
                                        checked = songItem.id in selection,
                                        onCheckedChange = onCheckedChange
                                    )
                                } else {
                                    IconButton(onClick = {
                                        menuState.show {
                                            YouTubeSongMenu(songItem, navController, menuState::dismiss)
                                        }
                                    }) {
                                        Icon(painterResource(R.drawable.more_vert), null)
                                    }
                                }
                            }
                        )
                    }

                    if (isLoadingMore) {
                        item(key = "loading_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ContainedLoadingIndicator()
                            }
                        }
                    }

                    if (relatedItems.isNotEmpty() && !isSearching) {
                        item(key = "related_title") {
                            NavigationTitle(
                                title = relatedTitle ?: stringResource(R.string.you_might_also_like),
                                modifier = Modifier.animateItem()
                            )
                        }

                        item(key = "related_items") {
                            LazyRow(
                                contentPadding = WindowInsets.systemBars
                                    .only(WindowInsetsSides.Horizontal)
                                    .add(WindowInsets(left = 10.dp, right = 10.dp))
                                    .asPaddingValues(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                            ) {
                                items(
                                    items = relatedItems,
                                    key = { it.id }
                                ) { item ->
                                    YouTubeGridItem(
                                        item = item,
                                        isActive = when (item) {
                                            is SongItem -> mediaMetadata?.id == item.id
                                            is AlbumItem -> mediaMetadata?.album?.id == item.id
                                            else -> false
                                        },
                                        isPlaying = isPlaying,
                                        coroutineScope = coroutineScope,
                                        thumbnailRatio = 1f,
                                        modifier = Modifier.combinedClickable(
                                            onClick = {
                                                when (item) {
                                                    is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                                    is AlbumItem -> navController.navigate("album/${item.id}")
                                                    is ArtistItem -> navController.navigate("artist/${item.id}")
                                                    is SongItem -> playerConnection.playQueue(
                                                        YouTubeQueue(WatchEndpoint(videoId = item.id))
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    when (item) {
                                                        is PlaylistItem -> YouTubePlaylistMenu(
                                                            playlist = item,
                                                            coroutineScope = coroutineScope,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                        is SongItem -> YouTubeSongMenu(
                                                            song = item,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                        is AlbumItem -> YouTubeAlbumMenu(
                                                            albumItem = item,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                        is ArtistItem -> YouTubeArtistMenu(
                                                            artist = item,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    )
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(Modifier.height(50.dp))
                    }
                }
            }
        }

        ExpressiveCollapsingTopBar(
            title = playlist?.title.orEmpty(),
            isScrolledPastHero = isScrolledPastHero || !hasBleedHero,
            onBackClick = {
                if (isSearching) {
                    isSearching = false
                    query = TextFieldValue()
                } else if (inSelectMode) {
                    onExitSelectionMode()
                } else {
                    navController.navigateUp()
                }
            },
            onBackLongClick = {
                if (!isSearching && !inSelectMode) {
                    navController.backToMain()
                }
            },
            scrollBehavior = scrollBehavior,
            isSearching = isSearching,
            searchQuery = query,
            onSearchQueryChange = { query = it },
            searchFocusRequester = focusRequester,
            inSelectMode = inSelectMode,
            selectedCount = selection.size,
            allSelected = selection.size == filteredSongs.size && selection.isNotEmpty(),
            onExitSelectionMode = onExitSelectionMode,
            onToggleSelectAll = {
                if (selection.size == filteredSongs.size) {
                    selection.clear()
                } else {
                    selection.clear()
                    selection.addAll(filteredSongs.map { it.second.id })
                }
            },
            onSelectionMoreClick = {
                menuState.show {
                    YouTubeSelectionSongMenu(
                        songSelection = filteredSongs.filter { it.second.id in selection }
                            .map { it.second },
                        onDismiss = menuState::dismiss,
                        clearAction = onExitSelectionMode,
                    )
                }
            },
            floatingActions = { isFloating ->
                ExpressiveTopBarActionButton(
                    iconRes = R.drawable.search,
                    contentDescription = stringResource(R.string.search),
                    isFloating = isFloating,
                    onClick = { isSearching = true },
                    modifier = Modifier.testTag("online_playlist_search_button"),
                )
                playlist?.let { currentPlaylist ->
                    ExpressiveTopBarActionButton(
                        iconRes = R.drawable.more_vert,
                        contentDescription = stringResource(R.string.more_options),
                        isFloating = isFloating,
                        onClick = {
                            menuState.show {
                                YouTubePlaylistMenu(
                                    playlist = currentPlaylist,
                                    songs = songs,
                                    coroutineScope = coroutineScope,
                                    onDismiss = menuState::dismiss,
                                    onEdit = if (currentPlaylist.isEditable && currentPlaylist.id != "LM") {
                                        { showEditDialog = true }
                                    } else null,
                                )
                            }
                        },
                        modifier = Modifier.testTag("online_playlist_top_more_button"),
                    )
                }
            },
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun OnlinePlaylistHeader(
    playlist: PlaylistItem,
    songs: List<SongItem>,
    dbPlaylist: Playlist?,
    lazyListState: LazyListState,
    navController: NavController,
    coroutineScope: CoroutineScope,
    continuation: String?,
    onEdit: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val hasExplicitContent = remember(songs) {
        songs.any { it.explicit }
    }
    val totalDuration = remember(songs) {
        songs.sumOf { it.duration ?: 0 }
    }
    val durationText = remember(totalDuration) {
        val hours = totalDuration / 3600
        val minutes = (totalDuration % 3600) / 60
        if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
    val isCurrentPlaylistPlaying = remember(isPlaying, mediaMetadata?.id, songs) {
        isPlaying && mediaMetadata?.id != null && songs.any { it.id == mediaMetadata?.id }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ExpressiveBleedHero(
            lazyListState = lazyListState,
            artworkUrls = listOfNotNull(playlist.thumbnail),
            accentSeedUrl = playlist.thumbnail,
            emptyPlaceholderIcon = R.drawable.queue_music,
        ) {
            Text(
                text = playlist.title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 34.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )

            playlist.author?.name?.let { authorName ->
                Spacer(Modifier.height(10.dp))
                ExpressiveAuthorChip(
                    name = authorName,
                    avatarUrl = playlist.authorThumbnail,
                    onClick = playlist.author?.id?.let { authorId ->
                        { navController.navigate("artist/$authorId") }
                    },
                )
            }

            Spacer(Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ExpressiveMetadataChip(
                    text = stringResource(R.string.detail_playlist_badge),
                    iconRes = R.drawable.queue_music,
                    badgeShape = MaterialShapes.Cookie9Sided.toShape(),
                )
                ExpressiveMetadataChip(
                    text = pluralStringResource(R.plurals.n_song, songs.size, songs.size),
                )
                if (totalDuration > 0) {
                    ExpressiveMetadataChip(text = durationText)
                }
                if (hasExplicitContent) {
                    ExpressiveMetadataChip(
                        text = stringResource(R.string.explicit),
                        iconRes = R.drawable.explicit,
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            ExpressivePlayShuffleSplitBar(
                isPlayingCurrentCollection = isCurrentPlaylistPlaying,
                onPlayPauseClick = {
                    if (isCurrentPlaylistPlaying) {
                        playerConnection.togglePlayPause()
                    } else if (songs.isNotEmpty()) {
                        val isRadio = playlist.id.startsWith("RD") || playlist.id.startsWith("VLRD")
                        val queue = if (isRadio) {
                            YouTubeQueue(
                                endpoint = WatchEndpoint(
                                    videoId = songs.firstOrNull()?.id,
                                    playlistId = playlist.id,
                                ),
                                preloadItem = songs.firstOrNull()?.toMediaMetadata(),
                            )
                        } else {
                            YouTubePlaylistQueue(
                                playlistId = playlist.id,
                                playlistTitle = playlist.title,
                                initialSongs = songs,
                                initialContinuation = continuation,
                            )
                        }
                        playerConnection.playQueue(queue)
                    }
                },
                onShuffleClick = {
                    if (songs.isNotEmpty()) {
                        val isRadio = playlist.id.startsWith("RD") || playlist.id.startsWith("VLRD")
                        val queue = if (isRadio) {
                            val randomSong = songs.randomOrNull()
                            YouTubeQueue(
                                endpoint = WatchEndpoint(
                                    videoId = randomSong?.id,
                                    playlistId = playlist.id,
                                ),
                                preloadItem = randomSong?.toMediaMetadata(),
                            )
                        } else {
                            YouTubePlaylistQueue(
                                playlistId = playlist.id,
                                playlistTitle = playlist.title,
                                initialSongs = songs.shuffled(),
                                initialContinuation = continuation,
                            )
                        }
                        playerConnection.playQueue(queue)
                    }
                },
                isSaved = dbPlaylist?.playlist?.bookmarkedAt != null,
                onSaveClick = {
                    coroutineScope.launch(Dispatchers.IO) {
                        if (dbPlaylist != null) {
                            database.withTransaction {
                                val currentPlaylist = dbPlaylist.playlist
                                update(currentPlaylist, playlist)
                                update(currentPlaylist.toggleLike())
                            }
                        } else {
                            database.withTransaction {
                                val playlistEntity = PlaylistEntity(
                                    name = playlist.title,
                                    browseId = playlist.id,
                                    thumbnailUrl = playlist.thumbnail,
                                    isEditable = playlist.isEditable,
                                    remoteSongCount = playlist.songCountText?.let {
                                        Regex("""\d+""").find(it)?.value?.toIntOrNull()
                                    },
                                    playEndpointParams = playlist.playEndpoint?.params,
                                    shuffleEndpointParams = playlist.shuffleEndpoint?.params,
                                    radioEndpointParams = playlist.radioEndpoint?.params,
                                    description = playlist.description,
                                ).toggleLike()
                                insert(playlistEntity)
                                songs.map { it.toMediaMetadata() }
                                    .onEach { insert(it) }
                                    .mapIndexed { index, song ->
                                        PlaylistSongMap(
                                            songId = song.id,
                                            playlistId = playlistEntity.id,
                                            position = index,
                                            setVideoId = song.setVideoId,
                                        )
                                    }
                                    .forEach { insert(it) }
                            }
                        }
                    }
                },
            )
        }

        val description = playlist.description
        if (!description.isNullOrBlank()) {
            ExpressiveAboutCard(
                heading = stringResource(R.string.about_playlist),
                text = description,
                onEditClick = onEdit,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }
}