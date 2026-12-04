/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.music.innertube.models.WatchEndpoint
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.StatPeriod
import com.music.vivi.extensions.toMediaItem
import com.music.vivi.models.toMediaMetadata
import com.music.vivi.playback.queues.ListQueue
import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.ui.component.ExpressiveAlbumCarouselCard
import com.music.vivi.ui.component.ExpressiveArtistCarouselCard
import com.music.vivi.ui.component.ExpressiveStatsEmptyCard
import com.music.vivi.ui.component.ExpressiveStatsPeriodFilter
import com.music.vivi.ui.component.ExpressiveStatsSectionHeader
import com.music.vivi.ui.component.HideOnScrollFAB
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.LocalMenuState
import com.music.vivi.ui.component.MostPlayedArtistHeroCard
import com.music.vivi.ui.component.MostPlayedSongHeroCard
import com.music.vivi.ui.component.RankedSongExpressiveRow
import com.music.vivi.ui.component.TotalListeningTimeHeroCard
import com.music.vivi.ui.menu.AlbumMenu
import com.music.vivi.ui.menu.ArtistMenu
import com.music.vivi.ui.menu.SongMenu
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.viewmodels.StatsViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private const val DEFAULT_VISIBLE_SONGS = 10

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun StatsScreen(
    navController: NavController,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val context = LocalContext.current

    val indexChips by viewModel.indexChips.collectAsState()
    val mostPlayedSongs by viewModel.mostPlayedSongs.collectAsState()
    val mostPlayedSongsStats by viewModel.mostPlayedSongsStats.collectAsState()
    val mostPlayedArtists by viewModel.mostPlayedArtists.collectAsState()
    val mostPlayedAlbums by viewModel.mostPlayedAlbums.collectAsState()
    val firstEvent by viewModel.firstEvent.collectAsState()
    val currentDate = remember { LocalDateTime.now() }

    val totalPlayTime by viewModel.totalPlayTime.collectAsState()
    val allTimePlayTime by viewModel.allTimePlayTime.collectAsState()
    val uniqueSongsCount by viewModel.uniqueSongsCount.collectAsState()
    val uniqueArtistsCount by viewModel.uniqueArtistsCount.collectAsState()
    val uniqueAlbumsCount by viewModel.uniqueAlbumsCount.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val selectedOption by viewModel.selectedOption.collectAsState()
    var showAllSongs by remember { mutableStateOf(false) }

    val songById = remember(mostPlayedSongs) {
        mostPlayedSongs.associateBy { it.id }
    }

    val weeklyDates = remember(firstEvent, currentDate) {
        if (firstEvent != null) {
            val formatter = DateTimeFormatter.ofPattern("dd MMM")
            generateSequence(currentDate) { it.minusWeeks(1) }
                .takeWhile { it.isAfter(firstEvent?.event?.timestamp?.minusWeeks(1)) }
                .mapIndexed { index, date ->
                    val endDate = date.plusWeeks(1).minusDays(1).coerceAtMost(currentDate)
                    val startDateFormatted = formatter.format(date)
                    val endDateFormatted = formatter.format(endDate)

                    val startMonth = date.month
                    val endMonth = endDate.month
                    val startYear = date.year
                    val endYear = endDate.year

                    val text = when {
                        startYear != currentDate.year -> "$startDateFormatted, $startYear - $endDateFormatted, $endYear"
                        startMonth != endMonth -> "$startDateFormatted - $endDateFormatted"
                        else -> "${date.dayOfMonth} - $endDateFormatted"
                    }
                    Pair(index, text)
                }.toList()
        } else {
            emptyList()
        }
    }

    val monthlyDates = remember(firstEvent, currentDate) {
        if (firstEvent != null) {
            val formatter = DateTimeFormatter.ofPattern("MMM")
            generateSequence(
                currentDate.plusMonths(1).withDayOfMonth(1).minusDays(1)
            ) { it.minusMonths(1) }
                .takeWhile {
                    it.isAfter(
                        firstEvent
                            ?.event
                            ?.timestamp
                            ?.withDayOfMonth(1),
                    )
                }.mapIndexed { index, date ->
                    val formattedDate = formatter.format(date)
                    val text = if (date.year != currentDate.year) {
                        "$formattedDate ${date.year}"
                    } else {
                        formattedDate
                    }
                    Pair(index, text)
                }.toList()
        } else {
            emptyList()
        }
    }

    val yearlyDates = remember(firstEvent, currentDate) {
        if (firstEvent != null) {
            generateSequence(
                currentDate
                    .plusYears(1)
                    .withDayOfYear(1)
                    .minusDays(1),
            ) { it.minusYears(1) }
                .takeWhile {
                    it.isAfter(
                        firstEvent
                            ?.event
                            ?.timestamp,
                    )
                }.mapIndexed { index, date ->
                    Pair(index, "${date.year}")
                }.toList()
        } else {
            emptyList()
        }
    }

    val periodOptions = listOf(
        OptionStats.CONTINUOUS to stringResource(id = R.string.continuous),
        OptionStats.WEEKS to stringResource(R.string.weeks),
        OptionStats.MONTHS to stringResource(R.string.months),
        OptionStats.YEARS to stringResource(R.string.years),
    )

    val activeChips = when (selectedOption) {
        OptionStats.WEEKS -> weeklyDates
        OptionStats.MONTHS -> monthlyDates
        OptionStats.YEARS -> yearlyDates
        OptionStats.CONTINUOUS -> listOf(
            StatPeriod.ALL.ordinal to stringResource(R.string.filter_all),
            StatPeriod.WEEK_1.ordinal to pluralStringResource(R.plurals.n_week, 1, 1),
            StatPeriod.MONTH_1.ordinal to pluralStringResource(R.plurals.n_month, 1, 1),
            StatPeriod.MONTH_3.ordinal to pluralStringResource(R.plurals.n_month, 3, 3),
            StatPeriod.MONTH_6.ordinal to pluralStringResource(R.plurals.n_month, 6, 6),
            StatPeriod.YEAR_1.ordinal to pluralStringResource(R.plurals.n_year, 1, 1),
        )
    }

    val hasAnyStats = totalPlayTime > 0L ||
        mostPlayedSongsStats.isNotEmpty() ||
        mostPlayedArtists.isNotEmpty() ||
        mostPlayedAlbums.isNotEmpty()

    val topSong = mostPlayedSongsStats.firstOrNull()
    val topArtist = mostPlayedArtists.firstOrNull()
    val maxSongPlayCount = topSong?.songCountListened?.coerceAtLeast(1) ?: 1
    val visibleSongs = if (showAllSongs) {
        mostPlayedSongsStats
    } else {
        mostPlayedSongsStats.take(DEFAULT_VISIBLE_SONGS)
    }

    val openSongMenu: (String, Int) -> Unit = { songId, fallbackIndex ->
        val originalSong = songById[songId] ?: mostPlayedSongs.getOrNull(fallbackIndex)
        if (originalSong != null) {
            menuState.show {
                SongMenu(
                    originalSong = originalSong,
                    navController = navController,
                    onDismiss = menuState::dismiss,
                )
            }
        }
    }

    val playOrToggleSong: (String, Int) -> Unit = { songId, fallbackIndex ->
        if (songId == mediaMetadata?.id) {
            playerConnection.togglePlayPause()
        } else {
            val preloadSong = songById[songId] ?: mostPlayedSongs.getOrNull(fallbackIndex)
            playerConnection.playQueue(
                YouTubeQueue(
                    endpoint = WatchEndpoint(songId),
                    preloadItem = preloadSong?.toMediaMetadata(),
                ),
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = LocalPlayerAwareWindowInsets.current
                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                .asPaddingValues(),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)
                ),
        ) {
            item(key = "period_filter") {
                ExpressiveStatsPeriodFilter(
                    options = periodOptions,
                    selectedOption = selectedOption,
                    onOptionSelected = { option ->
                        showAllSongs = false
                        viewModel.selectedOption.value = option
                        viewModel.indexChips.value = if (option == OptionStats.CONTINUOUS) {
                            StatPeriod.ALL.ordinal
                        } else {
                            0
                        }
                    },
                    chips = activeChips,
                    currentChipValue = indexChips,
                    onChipSelected = { chipValue ->
                        showAllSongs = false
                        viewModel.indexChips.value = chipValue
                    },
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .padding(top = 8.dp, bottom = 16.dp)
                        .animateItem(),
                )
            }

            if (!hasAnyStats) {
                item(key = "empty_state") {
                    ExpressiveStatsEmptyCard(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .padding(top = 8.dp)
                            .animateItem(),
                    )
                }
            } else {
                item(key = "hero_listening_time") {
                    TotalListeningTimeHeroCard(
                        totalPlayTimeMs = totalPlayTime,
                        allTimePlayTimeMs = allTimePlayTime,
                        showAllTimeBadge = !(selectedOption == OptionStats.CONTINUOUS &&
                            indexChips == StatPeriod.ALL.ordinal),
                        uniqueSongsCount = uniqueSongsCount,
                        uniqueArtistsCount = uniqueArtistsCount,
                        uniqueAlbumsCount = uniqueAlbumsCount,
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .padding(horizontal = 16.dp)
                            .animateItem(),
                    )
                }

                if (topSong != null) {
                    item(key = "hero_most_played_song") {
                        MostPlayedSongHeroCard(
                            song = topSong,
                            isActive = topSong.id == mediaMetadata?.id,
                            isPlaying = isPlaying,
                            onClick = { playOrToggleSong(topSong.id, 0) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                openSongMenu(topSong.id, 0)
                            },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(start = 16.dp, end = 16.dp, top = 14.dp)
                                .animateItem(),
                        )
                    }
                }

                if (topArtist != null) {
                    item(key = "hero_most_played_artist") {
                        MostPlayedArtistHeroCard(
                            artist = topArtist,
                            onClick = { navController.navigate("artist/${topArtist.id}") },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    ArtistMenu(
                                        originalArtist = topArtist,
                                        coroutineScope = coroutineScope,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(start = 16.dp, end = 16.dp, top = 14.dp)
                                .animateItem(),
                        )
                    }
                }

                if (mostPlayedSongsStats.isNotEmpty()) {
                    item(key = "section_top_songs_header") {
                        ExpressiveStatsSectionHeader(
                            title = stringResource(R.string.stats_top_songs),
                            count = mostPlayedSongsStats.size,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(top = 24.dp, bottom = 8.dp)
                                .animateItem(),
                        )
                    }

                    itemsIndexed(
                        items = visibleSongs,
                        key = { _, song -> "ranked_song_${song.id}" },
                    ) { index, song ->
                        RankedSongExpressiveRow(
                            rank = index + 1,
                            song = song,
                            maxPlayCount = maxSongPlayCount,
                            isFirst = index == 0,
                            isLast = index == visibleSongs.lastIndex,
                            isActive = song.id == mediaMetadata?.id,
                            isPlaying = isPlaying,
                            onClick = { playOrToggleSong(song.id, index) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                openSongMenu(song.id, index)
                            },
                            onMenuClick = { openSongMenu(song.id, index) },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(bottom = if (index < visibleSongs.lastIndex) 2.dp else 0.dp)
                                .animateItem(),
                        )
                    }

                    if (mostPlayedSongsStats.size > DEFAULT_VISIBLE_SONGS) {
                        item(key = "songs_expand_toggle") {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                FilledTonalButton(
                                    onClick = { showAllSongs = !showAllSongs },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("stats_songs_expand_toggle"),
                                ) {
                                    Text(
                                        text = if (showAllSongs) {
                                            stringResource(R.string.show_less_action)
                                        } else {
                                            stringResource(R.string.show_all_count, mostPlayedSongsStats.size)
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        painter = painterResource(
                                            if (showAllSongs) R.drawable.expand_less else R.drawable.expand_more
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (mostPlayedArtists.isNotEmpty()) {
                    item(key = "section_top_artists_header") {
                        ExpressiveStatsSectionHeader(
                            title = stringResource(R.string.top_artists),
                            count = mostPlayedArtists.size,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(top = 24.dp, bottom = 8.dp)
                                .animateItem(),
                        )
                    }

                    item(key = "section_top_artists_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(),
                        ) {
                            itemsIndexed(
                                items = mostPlayedArtists,
                                key = { _, artist -> "artist_${artist.id}" },
                            ) { index, artist ->
                                ExpressiveArtistCarouselCard(
                                    rank = index + 1,
                                    artist = artist,
                                    onClick = { navController.navigate("artist/${artist.id}") },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuState.show {
                                            ArtistMenu(
                                                originalArtist = artist,
                                                coroutineScope = coroutineScope,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }

                if (mostPlayedAlbums.isNotEmpty()) {
                    item(key = "section_top_albums_header") {
                        ExpressiveStatsSectionHeader(
                            title = stringResource(R.string.stats_top_albums),
                            count = mostPlayedAlbums.size,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(top = 24.dp, bottom = 8.dp)
                                .animateItem(),
                        )
                    }

                    item(key = "section_top_albums_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(),
                        ) {
                            itemsIndexed(
                                items = mostPlayedAlbums,
                                key = { _, album -> "album_${album.id}" },
                            ) { index, album ->
                                ExpressiveAlbumCarouselCard(
                                    rank = index + 1,
                                    album = album,
                                    isActive = album.id == mediaMetadata?.album?.id,
                                    isPlaying = isPlaying,
                                    onClick = { navController.navigate("album/${album.id}") },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuState.show {
                                            AlbumMenu(
                                                originalAlbum = album,
                                                navController = navController,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bottom_fab_spacer") {
                Spacer(modifier = Modifier.height(92.dp))
            }
        }

        // FAB to shuffle most played songs
        if (mostPlayedSongs.isNotEmpty()) {
            HideOnScrollFAB(
                visible = true,
                lazyListState = lazyListState,
                icon = R.drawable.shuffle,
                onClick = {
                    playerConnection.playQueue(
                        ListQueue(
                            title = context.getString(R.string.most_played_songs),
                            items = mostPlayedSongs.map { it.toMediaMetadata().toMediaItem() }.shuffled(),
                        ),
                    )
                },
            )
        }

        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.stats),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain,
                ) {
                    Icon(
                        painterResource(R.drawable.arrow_back),
                        contentDescription = null,
                    )
                }
            },
            actions = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = { navController.navigate("settings/listening_summary") },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.testTag("stats_listening_summary_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.history),
                            contentDescription = stringResource(R.string.stats_listening_summary_desc),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { navController.navigate("wrapped") },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("stats_wrapped_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.sparks),
                            contentDescription = stringResource(R.string.stats_wrapped_desc),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
    }
}

enum class OptionStats { WEEKS, MONTHS, YEARS, CONTINUOUS }
