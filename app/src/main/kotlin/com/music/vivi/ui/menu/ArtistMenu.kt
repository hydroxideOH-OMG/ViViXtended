/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.menu

import android.content.Intent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalListenTogetherManager
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.ArtistSongSortType
import com.music.vivi.db.entities.Artist
import com.music.vivi.db.entities.SpeedDialItem
import com.music.vivi.extensions.toMediaItem
import com.music.vivi.playback.queues.ListQueue
import com.music.vivi.ui.component.ExpressiveMenuHeaderActionButton
import com.music.vivi.ui.component.ExpressiveMenuHeaderCard
import com.music.vivi.ui.component.ExpressiveMenuSectionLabel
import com.music.vivi.ui.component.ExpressiveQuickAction
import com.music.vivi.ui.component.ExpressiveQuickActionRow
import com.music.vivi.ui.component.Material3MenuGroup
import com.music.vivi.ui.component.Material3MenuItemData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ArtistMenu(
    originalArtist: Artist,
    coroutineScope: CoroutineScope,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val listenTogetherManager = LocalListenTogetherManager.current
    val isGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost
    val artistState = database.artist(originalArtist.id).collectAsState(initial = originalArtist)
    val artist = artistState.value ?: originalArtist
    val isPinned by database.speedDialDao.isPinned(artist.id).collectAsState(initial = false)
    val isSubscribed = artist.artist.bookmarkedAt != null

    val quickActions = buildList {
        if (!isGuest && artist.songCount > 0) {
            add(
                ExpressiveQuickAction(
                    icon = R.drawable.play,
                    label = stringResource(R.string.play),
                    highlighted = true,
                    onClick = {
                        coroutineScope.launch {
                            val songs = withContext(Dispatchers.IO) {
                                database
                                    .artistSongs(artist.id, ArtistSongSortType.CREATE_DATE, true)
                                    .first()
                                    .map { it.toMediaItem() }
                            }
                            playerConnection.playQueue(
                                ListQueue(
                                    title = artist.artist.name,
                                    items = songs,
                                ),
                            )
                        }
                        onDismiss()
                    }
                )
            )
            add(
                ExpressiveQuickAction(
                    icon = R.drawable.shuffle,
                    label = stringResource(R.string.shuffle),
                    onClick = {
                        coroutineScope.launch {
                            val songs = withContext(Dispatchers.IO) {
                                database
                                    .artistSongs(artist.id, ArtistSongSortType.CREATE_DATE, true)
                                    .first()
                                    .map { it.toMediaItem() }
                                    .shuffled()
                            }
                            playerConnection.playQueue(
                                ListQueue(
                                    title = artist.artist.name,
                                    items = songs,
                                ),
                            )
                        }
                        onDismiss()
                    }
                )
            )
        }
        if (artist.artist.isYouTubeArtist) {
            add(
                ExpressiveQuickAction(
                    icon = R.drawable.share,
                    label = stringResource(R.string.share),
                    onClick = {
                        onDismiss()
                        val intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "https://music.youtube.com/channel/${artist.id}"
                            )
                        }
                        context.startActivity(Intent.createChooser(intent, null))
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
                artworkUrl = artist.artist.thumbnailUrl,
                title = artist.artist.name,
                subtitle = if (artist.songCount > 0) {
                    pluralStringResource(R.plurals.n_song, artist.songCount, artist.songCount)
                } else null,
                artworkShape = CircleShape,
                placeholderIcon = R.drawable.artist,
                trailingContent = {
                    ExpressiveMenuHeaderActionButton(
                        icon = if (isSubscribed) R.drawable.subscribed else R.drawable.subscribe,
                        contentDescription = stringResource(
                            if (isSubscribed) R.string.subscribed else R.string.subscribe
                        ),
                        active = isSubscribed,
                        onClick = {
                            database.transaction {
                                update(artist.artist.toggleLike())
                            }
                        },
                    )
                },
            )
        }

        if (quickActions.isNotEmpty()) {
            item { Spacer(modifier = Modifier.height(12.dp)) }
            item {
                ExpressiveQuickActionRow(actions = quickActions)
            }
        }

        item {
            ExpressiveMenuSectionLabel(text = stringResource(R.string.menu_section_library))
            Material3MenuGroup(
                expressive = true,
                items = listOf(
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
                                    database.speedDialDao.delete(artist.id)
                                } else {
                                    database.speedDialDao.insert(
                                        SpeedDialItem(
                                            id = artist.id,
                                            title = artist.artist.name,
                                            subtitle = null,
                                            thumbnailUrl = artist.artist.thumbnailUrl,
                                            type = "ARTIST"
                                        )
                                    )
                                }
                            }
                            onDismiss()
                        }
                    ),
                    Material3MenuItemData(
                        title = {
                            Text(
                                text = stringResource(
                                    if (isSubscribed) R.string.subscribed else R.string.subscribe
                                )
                            )
                        },
                        icon = {
                            Icon(
                                painter = painterResource(
                                    if (isSubscribed) R.drawable.subscribed else R.drawable.subscribe
                                ),
                                contentDescription = null,
                            )
                        },
                        isSelected = isSubscribed,
                        onClick = {
                            database.transaction {
                                update(artist.artist.toggleLike())
                            }
                        }
                    )
                )
            )
        }
    }
}
