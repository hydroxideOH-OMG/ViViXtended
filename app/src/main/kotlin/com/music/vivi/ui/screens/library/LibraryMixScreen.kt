/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.delay
import coil3.compose.AsyncImage
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.ui.theme.LocalPureBlack
import com.music.vivi.constants.CONTENT_TYPE_HEADER
import com.music.vivi.constants.CONTENT_TYPE_PLAYLIST
import com.music.vivi.constants.GridItemSize
import com.music.vivi.constants.GridItemsSizeKey
import com.music.vivi.constants.GridThumbnailHeight
import com.music.vivi.constants.SmallGridThumbnailHeight
import com.music.vivi.constants.ThumbnailCornerRadius
import com.music.vivi.constants.MixSortDescendingKey
import com.music.vivi.constants.MixSortType
import com.music.vivi.constants.MixSortTypeKey
import com.music.vivi.constants.PlaylistGridViewKey
import com.music.vivi.constants.LibraryMixIsGridViewKey
import com.music.vivi.constants.ShowCachedPlaylistKey
import com.music.vivi.constants.ShowCommentButtonKey
import com.music.vivi.constants.ShowDownloadedPlaylistKey
import com.music.vivi.constants.ShowLikedPlaylistKey
import com.music.vivi.constants.ShowTopPlaylistKey
import com.music.vivi.constants.YtmSyncKey
import com.music.vivi.db.entities.Album
import com.music.vivi.db.entities.Artist
import com.music.vivi.db.entities.Playlist
import com.music.vivi.db.entities.PlaylistEntity
import com.music.vivi.extensions.reversed
import com.music.vivi.ui.component.CreatePlaylistDialog
import com.music.vivi.ui.component.LibraryAlbumGridItem
import com.music.vivi.ui.component.LibraryArtistGridItem
import com.music.vivi.ui.component.LibraryPlaylistGridItem
import com.music.vivi.ui.component.LibraryAlbumListItem
import com.music.vivi.ui.component.LibraryArtistListItem
import com.music.vivi.ui.component.LibraryPlaylistListItem
import com.music.vivi.ui.component.PlaylistListItem
import com.music.vivi.ui.component.LibrarySearchBar
import com.music.vivi.ui.component.LocalMenuState
import com.music.vivi.ui.component.PlaylistGridItem
import com.music.vivi.ui.component.shimmer.GridItemPlaceHolder
import com.music.vivi.ui.component.shimmer.ShimmerHost
import com.music.vivi.utils.PlaylistLinkImporter
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.utils.rememberPreference
import com.music.vivi.viewmodels.LibraryMixViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState

enum class LibraryFilterType { ALL, ARTIST, ALBUM, PLAYLIST }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryMixScreen(
    navController: NavController,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val parentEntry = remember(backStackEntry) {
        navController.getBackStackEntry(navController.graph.id)
    }
    val viewModel: LibraryMixViewModel = hiltViewModel(parentEntry)
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val (sortType, onSortTypeChange) = rememberEnumPreference(
        MixSortTypeKey,
        MixSortType.CREATE_DATE
    )
    val (sortDescending, onSortDescendingChange) = rememberPreference(MixSortDescendingKey, true)
    val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)

    val (ytmSync) = rememberPreference(YtmSyncKey, true)

    val topSizeValue by viewModel.topValue.collectAsState(initial = "50")
    val topSize = topSizeValue.toIntOrNull() ?: 50
    val likedCount by viewModel.likedCount.collectAsState()
    val downloadedCount by viewModel.downloadedCount.collectAsState()
    val topCount by viewModel.topCount.collectAsState()
    val cachedCount by viewModel.cachedCount.collectAsState()
    val recentLikedThumbnails by viewModel.recentLikedThumbnails.collectAsState()
    val recentDownloadedThumbnails by viewModel.recentDownloadedThumbnails.collectAsState()
    val likedPlaylist =
        Playlist(
            playlist = PlaylistEntity(
                id = UUID.randomUUID().toString(),
                name = stringResource(R.string.liked)
            ),
            songCount = 0,
            songThumbnails = emptyList(),
        )

    val downloadPlaylist =
        Playlist(
            playlist = PlaylistEntity(
                id = UUID.randomUUID().toString(),
                name = stringResource(R.string.offline)
            ),
            songCount = 0,
            songThumbnails = emptyList(),
        )

    val topPlaylist =
        Playlist(
            playlist = PlaylistEntity(
                id = UUID.randomUUID().toString(),
                name = stringResource(R.string.my_top) + " $topSize"
            ),
            songCount = 0,
            songThumbnails = emptyList(),
        )

    val cachePlaylist =
        Playlist(
            playlist = PlaylistEntity(
                id = UUID.randomUUID().toString(),
                name = stringResource(R.string.cached_playlist)
            ),
            songCount = 0,
            songThumbnails = emptyList(),
        )

    val (showLiked) = rememberPreference(ShowLikedPlaylistKey, true)
    val (showDownloaded) = rememberPreference(ShowDownloadedPlaylistKey, true)
    val (showTop) = rememberPreference(ShowTopPlaylistKey, true)
    val (showCached) = rememberPreference(ShowCachedPlaylistKey, true)


    val filteredItems by viewModel.filteredUiItems.collectAsState()

    var activeFilter by rememberSaveable { mutableStateOf(LibraryFilterType.ALL) }
    
    val finalFilteredItems = remember(filteredItems, activeFilter) {
        when (activeFilter) {
            LibraryFilterType.ALL -> filteredItems
            LibraryFilterType.ARTIST -> filteredItems.filterIsInstance<Artist>()
            LibraryFilterType.ALBUM -> filteredItems.filterIsInstance<Album>()
            LibraryFilterType.PLAYLIST -> filteredItems.filterIsInstance<Playlist>()
        }
    }

    val isGridView = rememberPreference(LibraryMixIsGridViewKey, true)
    
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    val searchQuery by viewModel.searchQuery.collectAsState()
    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    var isImportProgressStarted by remember { mutableStateOf(false) }
    val importSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !(isImportProgressStarted && it == SheetValue.Hidden) }
    )
    var importUrl by rememberSaveable { mutableStateOf("") }
    var isFetchingImport by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    var importPreview by remember { mutableStateOf<PlaylistLinkImporter.ImportedPlaylistPreview?>(null) }
    var isImportFinished by remember { mutableStateOf(false) }
    var importProgressPercentage by remember { mutableIntStateOf(0) }
    val coroutineScope = rememberCoroutineScope()

    val importLinkErrorText = stringResource(R.string.import_playlist_link_error)
    LaunchedEffect(showImportDialog, importUrl) {
        if (!showImportDialog) return@LaunchedEffect
        val trimmed = importUrl.trim()
        if (trimmed.isEmpty()) {
            importPreview = null
            importError = null
            isFetchingImport = false
            return@LaunchedEffect
        }
        val looksLikePlaylistLink = trimmed.contains("spotify.com/playlist/", ignoreCase = true) ||
            trimmed.contains("music.apple.com/", ignoreCase = true) ||
            ((trimmed.contains("youtube.com", ignoreCase = true) || trimmed.contains("youtu.be", ignoreCase = true)) &&
                trimmed.contains("list=", ignoreCase = true))
        if (!looksLikePlaylistLink) {
            importPreview = null
            delay(400L)
            importError = importLinkErrorText
            return@LaunchedEffect
        }
        delay(400L)
        isFetchingImport = true
        importError = null
        viewModel.fetchPlaylistFromUrl(trimmed)
            .onSuccess { preview ->
                importPreview = preview
                isFetchingImport = false
            }
            .onFailure {
                importPreview = null
                isFetchingImport = false
                importError = importLinkErrorText
            }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onPlaylistCreated = { playlistId ->
                showCreatePlaylistDialog = false
                navController.navigate("local_playlist/$playlistId")
            }
        )
    }

    if (showImportDialog) {
        ModalBottomSheet(
            onDismissRequest = {
                if (!isFetchingImport && !isImportProgressStarted) {
                    showImportDialog = false
                    importError = null
                    importPreview = null
                }
            },
            sheetState = importSheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = if (LocalPureBlack.current) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            dragHandle = {
                BottomSheetDefaults.DragHandle(
                    width = 36.dp,
                    height = 4.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
            },
            properties = ModalBottomSheetProperties(
                shouldDismissOnBackPress = !isImportProgressStarted
            )
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.upload),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.import_playlist),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val showClear = importUrl.isNotEmpty() && !isImportProgressStarted
                val fieldShape = if (showClear) {
                    RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                } else {
                    CircleShape
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isImportProgressStarted) 0.55f else 1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(fieldShape)
                            .background(
                                if (importError != null) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .then(
                                if (importError != null) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.error, fieldShape)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 18.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.link),
                            contentDescription = null,
                            tint = if (importError != null) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (importUrl.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.import_playlist_link_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = importUrl,
                                onValueChange = {
                                    importUrl = it
                                    importError = null
                                },
                                enabled = !isImportProgressStarted,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (importError != null) MaterialTheme.colorScheme.onErrorContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = showClear,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 6.dp,
                                        bottomStart = 6.dp,
                                        topEnd = 24.dp,
                                        bottomEnd = 24.dp
                                    )
                                )
                                .background(
                                    if (importError != null) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.secondaryContainer
                                )
                                .clickable {
                                    importUrl = ""
                                    importError = null
                                    importPreview = null
                                }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = null,
                                tint = if (importError != null) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                val sourceLabel = when {
                    importUrl.contains("spotify.com/playlist/", ignoreCase = true) -> "Spotify"
                    importUrl.contains("music.apple.com/", ignoreCase = true) -> "Apple Music"
                    (importUrl.contains("youtube.com", ignoreCase = true) || importUrl.contains("youtu.be", ignoreCase = true)) &&
                        importUrl.contains("list=", ignoreCase = true) -> "YouTube Music"
                    else -> null
                }
                if (sourceLabel != null && importError == null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = sourceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                if (isFetchingImport) {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isImportProgressStarted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isImportFinished) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.check),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.imported_playlist),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "$importProgressPercentage%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearWavyProgressIndicator(
                            progress = { importProgressPercentage / 100f },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                importPreview?.let { preview ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            if (!preview.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = preview.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.playlist_play),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preview.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.n_song,
                                    preview.songs.size,
                                    preview.songs.size
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                importError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (importUrl.isBlank() && !isFetchingImport && !isImportProgressStarted) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.import_playlist_public_note),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        enabled = !isFetchingImport && !isImportProgressStarted,
                        onClick = {
                            showImportDialog = false
                            importError = null
                            importPreview = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(android.R.string.cancel),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        enabled = importPreview != null && !isFetchingImport && !isImportProgressStarted,
                        onClick = {
                            val preview = importPreview ?: return@Button
                            importProgressPercentage = 0
                            isImportFinished = false
                            isImportProgressStarted = true
                            coroutineScope.launch {
                                val playlistId = viewModel.importPlaylistPreview(preview) { percent ->
                                    importProgressPercentage = percent
                                }
                                importProgressPercentage = 100
                                isImportFinished = true
                                delay(800L)
                                isImportProgressStarted = false
                                isImportFinished = false
                                showImportDialog = false
                                importUrl = ""
                                importPreview = null
                                navController.navigate("local_playlist/$playlistId")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.import_action),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    val visibleStaticItems = remember(showLiked, showDownloaded, showTop, showCached, activeFilter) {
        buildList {
            if (activeFilter == LibraryFilterType.ALL) {
                if (showLiked) add("liked")
                if (showDownloaded && activeFilter == LibraryFilterType.ALL) add("downloaded")
                if (showTop) add("top")
                if (showCached) add("cached")
            }
        }
    }

    val totalListItems = if (!isGridView.value) finalFilteredItems.size else 0
    val getShapeForIndex: (Int) -> Shape = { index ->
        val size = totalListItems
        when {
            size == 1 -> RoundedCornerShape(20.dp)
            size == 0 -> RoundedCornerShape(0.dp)
            index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
            index == size - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
            else -> RoundedCornerShape(6.dp)
        }
    }

    val lazyListState = rememberLazyListState()
    val lazyGridState = rememberLazyGridState()
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazyGridState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    LaunchedEffect(Unit) {
         if (ytmSync) {
             withContext(Dispatchers.IO) {
                 viewModel.syncAllLibrary()
             }
         }
    }

    // Periodic auto-sync every 5 minutes while screen is open
    LaunchedEffect(ytmSync) {
        if (ytmSync) {
            while (true) {
                delay(60 * 1000L) // 1 minute
                viewModel.forceRefresh()
            }
        }
    }

    val isSyncing by viewModel.isSyncing.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()
    var isSortingShimmer by remember { mutableStateOf(false) }
    LaunchedEffect(isSortingShimmer) {
        if (isSortingShimmer) {
            delay(750L)
            isSortingShimmer = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = { viewModel.forceRefresh() },
        state = pullRefreshState,
        indicator = {},
        modifier = Modifier.fillMaxSize(),
    ) {
                LazyVerticalGrid(
                    state = lazyGridState,
                    columns = if (isGridView.value) {
                         GridCells.Adaptive(
                            minSize = GridThumbnailHeight + if (gridItemSize == GridItemSize.BIG) 24.dp else (-24).dp,
                         )
                    } else {
                         GridCells.Fixed(1)
                    },
                    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
                ) {
                    /*item(
                        key = "filter",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = CONTENT_TYPE_HEADER,
                    ) {
                        filterContent()
                    }*/

                    /*item(
                        key = "header",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = CONTENT_TYPE_HEADER,
                    ) {
                        headerContent()
                    }*/
                        item(
                            key = "filter_tabs",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = CONTENT_TYPE_HEADER,
                        ) {
                            ExpressiveLibraryFilterStrip(
                                activeFilter = activeFilter,
                                onFilterSelected = { activeFilter = it },
                            )
                        }

                        item(
                            key = "search_bar",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = CONTENT_TYPE_HEADER,
                        ) {
                            ExpressiveLibraryCommandBar(
                                searchQuery = searchQuery,
                                onSearchQueryChange = { viewModel.searchQuery.value = it },
                                sortType = sortType,
                                sortDescending = sortDescending,
                                onSortTypeChange = {
                                    if (activeFilter == LibraryFilterType.ALL && searchQuery.isEmpty() && isGridView.value) {
                                        isSortingShimmer = true
                                    }
                                    onSortTypeChange(it)
                                },
                                onSortDescendingChange = {
                                    if (activeFilter == LibraryFilterType.ALL && searchQuery.isEmpty() && isGridView.value) {
                                        isSortingShimmer = true
                                    }
                                    onSortDescendingChange(it)
                                },
                                isGridView = isGridView.value,
                                onToggleGridView = { isGridView.value = !isGridView.value },
                            )
                        }

                        item(
                            key = "sync_progress",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = CONTENT_TYPE_HEADER,
                        ) {
                            val showProgress = isSyncing || pullRefreshState.distanceFraction > 0f
                            AnimatedVisibility(
                                visible = showProgress,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    val percent = if (isSyncing) 100 else (pullRefreshState.distanceFraction.coerceIn(0f, 1f) * 100).toInt()
                                    Text(
                                        text = "${stringResource(R.string.syncing)} $percent%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    if (isSyncing) {
                                        LinearWavyProgressIndicator(
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        LinearWavyProgressIndicator(
                                            progress = { pullRefreshState.distanceFraction.coerceIn(0f, 1f) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                    if (activeFilter == LibraryFilterType.ALL && visibleStaticItems.isNotEmpty()) {
                        item(
                            key = "quick_access_group",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = { CONTENT_TYPE_PLAYLIST },
                        ) {
                            ExpressiveLibraryHeroBento(
                                showLiked = showLiked,
                                showDownloaded = showDownloaded,
                                showTop = showTop,
                                showCached = showCached,
                                likedCount = likedCount,
                                downloadedCount = downloadedCount,
                                topCount = topCount,
                                cachedCount = cachedCount,
                                topSize = topSize,
                                recentLikedThumbnails = recentLikedThumbnails,
                                onLikedClick = { navController.navigate("auto_playlist/liked") },
                                onDownloadedClick = { navController.navigate("auto_playlist/downloaded") },
                                onTopClick = { navController.navigate("top_playlist/$topSize") },
                                onCachedClick = { navController.navigate("cache_playlist/cached") },
                            )
                        }
                    }

                    if (activeFilter == LibraryFilterType.ALL && searchQuery.isEmpty() && isGridView.value) {
                        val rowItemWidth = if (gridItemSize == GridItemSize.BIG) GridThumbnailHeight + 24.dp else SmallGridThumbnailHeight + 24.dp
                        listOf(
                            Triple(LibraryFilterType.ARTIST, R.string.artists, finalFilteredItems.filterIsInstance<Artist>()),
                            Triple(LibraryFilterType.ALBUM, R.string.albums, finalFilteredItems.filterIsInstance<Album>()),
                            Triple(LibraryFilterType.PLAYLIST, R.string.playlists, finalFilteredItems.filterIsInstance<Playlist>())
                        ).forEach { (targetFilter, titleRes, sectionItems) ->
                            if (sectionItems.isNotEmpty()) {
                                item(
                                    key = "${targetFilter.name}_header",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = CONTENT_TYPE_HEADER,
                                ) {
                                    ExpressiveLibrarySectionHeader(
                                        title = stringResource(titleRes),
                                        count = sectionItems.size,
                                        onSeeAllClick = { activeFilter = targetFilter },
                                    )
                                }
                                item(
                                    key = "${targetFilter.name}_row",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    if (isSortingShimmer) {
                                        ShimmerHost {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp)
                                            ) {
                                                repeat(3) {
                                                    GridItemPlaceHolder(
                                                        thumbnailShape = if (targetFilter == LibraryFilterType.ARTIST) {
                                                            CircleShape
                                                        } else {
                                                            RoundedCornerShape(ThumbnailCornerRadius)
                                                        },
                                                        modifier = Modifier.width(rowItemWidth)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        val rowState = rememberLazyListState()
                                        val firstKey = sectionItems.firstOrNull()?.let {
                                            when (it) {
                                                is Artist -> it.id
                                                is Album -> it.id
                                                is Playlist -> it.id
                                                else -> it.hashCode()
                                            }
                                        }
                                        LaunchedEffect(firstKey) {
                                            if (rowState.firstVisibleItemIndex <= 1) {
                                                rowState.scrollToItem(0)
                                            }
                                        }
                                        LaunchedEffect(sortType, sortDescending) {
                                            rowState.scrollToItem(0)
                                        }
                                        LazyRow(
                                            state = rowState,
                                            contentPadding = PaddingValues(horizontal = 4.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(
                                                items = sectionItems,
                                                key = { item ->
                                                    when (item) {
                                                        is Artist -> item.id
                                                        is Album -> item.id
                                                        is Playlist -> item.id
                                                        else -> item.hashCode()
                                                    }
                                                }
                                            ) { item ->
                                                when (item) {
                                                    is Artist -> LibraryArtistGridItem(
                                                        navController = navController,
                                                        menuState = menuState,
                                                        coroutineScope = coroutineScope,
                                                        artist = item,
                                                        modifier = Modifier.width(rowItemWidth)
                                                    )
                                                    is Album -> LibraryAlbumGridItem(
                                                        navController = navController,
                                                        menuState = menuState,
                                                        coroutineScope = coroutineScope,
                                                        album = item,
                                                        isActive = item.id == mediaMetadata?.album?.id,
                                                        isPlaying = isPlaying,
                                                        modifier = Modifier.width(rowItemWidth)
                                                    )
                                                    is Playlist -> LibraryPlaylistGridItem(
                                                        playlist = item,
                                                        navController = navController,
                                                        menuState = menuState,
                                                        coroutineScope = coroutineScope,
                                                        modifier = Modifier.width(rowItemWidth)
                                                    )
                                                    else -> Unit
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item(
                            key = "collection_header",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = CONTENT_TYPE_HEADER,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.collection).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.8.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (LocalPureBlack.current) MaterialTheme.colorScheme.surfaceContainerLow
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = pluralStringResource(R.plurals.n_item, finalFilteredItems.size, finalFilteredItems.size),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        itemsIndexed(
                            items = finalFilteredItems,
                            key = { _, item ->
                                when (item) {
                                    is Playlist -> item.id
                                    is Album -> item.id
                                    is Artist -> item.id
                                    else -> item.hashCode()
                                }
                            }
                        ) { index, item ->
                            val modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null).fillMaxWidth()
                            val dynamicShape = getShapeForIndex(index)
                            when (item) {
                                is Playlist -> {
                                    if (isGridView.value) {
                                        LibraryPlaylistGridItem(
                                            playlist = item,
                                            navController = navController,
                                            menuState = menuState,
                                            coroutineScope = coroutineScope,
                                            modifier = modifier
                                        )
                                    } else {
                                        LibraryPlaylistListItem(
                                            playlist = item,
                                            navController = navController,
                                            menuState = menuState,
                                            coroutineScope = coroutineScope,
                                            shape = dynamicShape,
                                            modifier = modifier
                                        )
                                    }
                                }
                                is Album -> {
                                    if (isGridView.value) {
                                        LibraryAlbumGridItem(
                                            navController = navController,
                                            menuState = menuState,
                                            coroutineScope = coroutineScope,
                                            album = item,
                                            isActive = item.id == mediaMetadata?.album?.id,
                                            isPlaying = isPlaying,
                                            modifier = modifier
                                        )
                                    } else {
                                        LibraryAlbumListItem(
                                            navController = navController,
                                            menuState = menuState,
                                            album = item,
                                            isActive = item.id == mediaMetadata?.album?.id,
                                            isPlaying = isPlaying,
                                            shape = dynamicShape,
                                            modifier = modifier
                                        )
                                    }
                                }
                                is Artist -> {
                                    if (isGridView.value) {
                                        LibraryArtistGridItem(
                                            navController = navController,
                                            menuState = menuState,
                                            coroutineScope = coroutineScope,
                                            artist = item,
                                            modifier = modifier
                                        )
                                    } else {
                                        LibraryArtistListItem(
                                            navController = navController,
                                            menuState = menuState,
                                            coroutineScope = coroutineScope,
                                            artist = item,
                                            shape = dynamicShape,
                                            modifier = modifier
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

        FloatingActionButtonMenu(
            expanded = fabMenuExpanded,
            button = {
                ToggleFloatingActionButton(
                    checked = fabMenuExpanded,
                    onCheckedChange = { fabMenuExpanded = !fabMenuExpanded },
                ) {
                    Icon(
                        painter = painterResource(if (fabMenuExpanded) R.drawable.close else R.drawable.add),
                        contentDescription = stringResource(R.string.create_playlist),
                        tint = if (fabMenuExpanded) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
        ) {
            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    showCreatePlaylistDialog = true
                },
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.playlist_add),
                        contentDescription = null
                    )
                },
                text = { Text(text = stringResource(R.string.create_playlist)) }
            )
            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    importError = null
                    showImportDialog = true
                },
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.upload),
                        contentDescription = null
                    )
                },
                text = { Text(text = stringResource(R.string.import_action)) }
            )
        }
    }
}
