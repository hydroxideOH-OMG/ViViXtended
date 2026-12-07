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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.music.innertube.models.ArtistItem
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalListenTogetherManager
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.db.entities.ArtistEntity
import com.music.vivi.db.entities.SpeedDialItem
import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.ui.component.ExpressiveMenuHeaderActionButton
import com.music.vivi.ui.component.ExpressiveMenuHeaderCard
import com.music.vivi.ui.component.ExpressiveMenuSectionLabel
import com.music.vivi.ui.component.ExpressiveQuickAction
import com.music.vivi.ui.component.ExpressiveQuickActionRow
import com.music.vivi.ui.component.Material3MenuGroup
import com.music.vivi.ui.component.Material3MenuItemData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeArtistMenu(
    artist: ArtistItem,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val libraryArtist by database.artist(artist.id).collectAsState(initial = null)
    val listenTogetherManager = LocalListenTogetherManager.current
    val isGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost
    val isPinned by database.speedDialDao.isPinned(artist.id).collectAsState(initial = false)
    val coroutineScope = rememberCoroutineScope()
    val isSubscribed = libraryArtist?.artist?.bookmarkedAt != null

    val toggleSubscribe = {
        database.query {
            val currentArtist = libraryArtist
            if (currentArtist != null) {
                update(currentArtist.artist.toggleLike())
            } else {
                insert(
                    ArtistEntity(
                        id = artist.id,
                        name = artist.title,
                        channelId = artist.channelId,
                        thumbnailUrl = artist.thumbnail,
                    ).toggleLike()
                )
            }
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
                artworkUrl = artist.thumbnail,
                title = artist.title,
                subtitle = null,
                artworkShape = CircleShape,
                placeholderIcon = R.drawable.artist,
                trailingContent = {
                    ExpressiveMenuHeaderActionButton(
                        icon = if (isSubscribed) R.drawable.subscribed else R.drawable.subscribe,
                        contentDescription = stringResource(
                            if (isSubscribed) R.string.subscribed else R.string.subscribe
                        ),
                        active = isSubscribed,
                        onClick = toggleSubscribe,
                    )
                },
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        item {
            ExpressiveQuickActionRow(
                actions = buildList {
                    if (!isGuest) {
                        artist.radioEndpoint?.let { watchEndpoint ->
                            add(
                                ExpressiveQuickAction(
                                    icon = R.drawable.radio,
                                    label = stringResource(R.string.start_an_radio),
                                    highlighted = true,
                                    onClick = {
                                        playerConnection.playQueue(YouTubeQueue(watchEndpoint))
                                        onDismiss()
                                    }
                                )
                            )
                        }
                    }
                    add(
                        ExpressiveQuickAction(
                            icon = if (isPinned) R.drawable.remove else R.drawable.add,
                            label = stringResource(
                                if (isPinned) R.string.unpin_from_speed_dial else R.string.pin_to_speed_dial
                            ),
                            highlighted = isPinned,
                            onClick = {
                                coroutineScope.launch(Dispatchers.IO) {
                                    if (isPinned) {
                                        database.speedDialDao.delete(artist.id)
                                    } else {
                                        database.speedDialDao.insert(SpeedDialItem.fromYTItem(artist))
                                    }
                                }
                                onDismiss()
                            }
                        )
                    )
                    add(
                        ExpressiveQuickAction(
                            icon = R.drawable.share,
                            label = stringResource(R.string.share),
                            onClick = {
                                val intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, artist.shareLink)
                                }
                                context.startActivity(Intent.createChooser(intent, null))
                                onDismiss()
                            }
                        )
                    )
                }
            )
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
                        onClick = toggleSubscribe,
                    )
                )
            )
        }
    }
}
