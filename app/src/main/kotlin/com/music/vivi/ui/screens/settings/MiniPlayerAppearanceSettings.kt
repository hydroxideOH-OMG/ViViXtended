/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.constants.DefaultMiniPlayerButtonOrder
import com.music.vivi.constants.FrostedMiniPlayerKey
import com.music.vivi.constants.MiniPlayerActionButton
import com.music.vivi.constants.MiniPlayerBackgroundStyleKey
import com.music.vivi.constants.MiniPlayerButtonOrderKey
import com.music.vivi.constants.MiniPlayerMorphingArtworkKey
import com.music.vivi.constants.MiniPlayerShowAddToPlaylistKey
import com.music.vivi.constants.MiniPlayerShowCastKey
import com.music.vivi.constants.MiniPlayerShowFavoriteKey
import com.music.vivi.constants.MiniPlayerShowNextKey
import com.music.vivi.constants.MiniPlayerShowOutputKey
import com.music.vivi.constants.MiniPlayerShowPlayPauseKey
import com.music.vivi.constants.MiniPlayerShowPreviousKey
import com.music.vivi.constants.PlayerBackgroundStyle
import com.music.vivi.constants.PureBlackMiniPlayerKey
import com.music.vivi.constants.UseAppleMiniPlayerKey
import com.music.vivi.constants.UseNewMiniPlayerDesignKey
import com.music.vivi.constants.ViViXDefaults
import com.music.vivi.constants.parseMiniPlayerButtonOrder
import com.music.vivi.constants.serializeMiniPlayerButtonOrder
import com.music.vivi.ui.component.EnumDialog
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.component.MiniPlayerBackgroundStyleSheet
import com.music.vivi.ui.component.playerBackgroundStyleLabel
import com.music.vivi.ui.theme.LocalPureBlack
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.utils.listItemShape
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.utils.rememberPreference
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MiniPlayerAppearanceSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (useNewMiniPlayerDesign, onUseNewMiniPlayerDesignChange) = rememberPreference(
        UseNewMiniPlayerDesignKey,
        defaultValue = true,
    )
    val (useAppleMiniPlayer, onUseAppleMiniPlayerChange) = rememberPreference(
        UseAppleMiniPlayerKey,
        defaultValue = false,
    )
    val currentMiniPlayerDesign = remember(useNewMiniPlayerDesign, useAppleMiniPlayer) {
        when {
            useAppleMiniPlayer -> MiniPlayerDesignOption.APPLE
            useNewMiniPlayerDesign -> MiniPlayerDesignOption.NEW
            else -> MiniPlayerDesignOption.CLASSIC
        }
    }
    val (pureBlackMiniPlayer, onPureBlackMiniPlayerChange) = rememberPreference(
        PureBlackMiniPlayerKey,
        defaultValue = false,
    )
    val (frostedMiniPlayer, onFrostedMiniPlayerChange) = rememberPreference(
        FrostedMiniPlayerKey,
        defaultValue = false,
    )
    val (miniPlayerBackground, onMiniPlayerBackgroundChange) = rememberEnumPreference(
        MiniPlayerBackgroundStyleKey,
        defaultValue = ViViXDefaults.MINI_PLAYER_BACKGROUND_STYLE,
    )
    val (morphingArtwork, onMorphingArtworkChange) = rememberPreference(
        MiniPlayerMorphingArtworkKey,
        defaultValue = false,
    )

    // Visible Mini Player buttons & custom order
    val (showPrevious, onShowPreviousChange) = rememberPreference(MiniPlayerShowPreviousKey, defaultValue = false)
    val (showPlayPause, onShowPlayPauseChange) = rememberPreference(MiniPlayerShowPlayPauseKey, defaultValue = false)
    val (showNext, onShowNextChange) = rememberPreference(MiniPlayerShowNextKey, defaultValue = true)
    val (showFavorite, onShowFavoriteChange) = rememberPreference(MiniPlayerShowFavoriteKey, defaultValue = true)
    val (showCast, onShowCastChange) = rememberPreference(MiniPlayerShowCastKey, defaultValue = false)
    val (showOutput, onShowOutputChange) = rememberPreference(MiniPlayerShowOutputKey, defaultValue = false)
    val (showAddToPlaylist, onShowAddToPlaylistChange) = rememberPreference(MiniPlayerShowAddToPlaylistKey, defaultValue = false)
    val (buttonOrderRaw, onButtonOrderChange) = rememberPreference(
        MiniPlayerButtonOrderKey,
        defaultValue = DefaultMiniPlayerButtonOrder,
    )

    val availableMiniPlayerBackgroundStyles = remember {
        PlayerBackgroundStyle.entries.filter { it != PlayerBackgroundStyle.APPLE_MUSIC }
    }

    var showMiniPlayerDesignDialog by rememberSaveable { mutableStateOf(false) }
    var showMiniPlayerBackgroundSheet by rememberSaveable { mutableStateOf(false) }
    var showButtonOrderSheet by rememberSaveable { mutableStateOf(false) }

    if (showMiniPlayerDesignDialog) {
        EnumDialog(
            onDismiss = { showMiniPlayerDesignDialog = false },
            onSelect = { option ->
                when (option) {
                    MiniPlayerDesignOption.CLASSIC -> {
                        onUseAppleMiniPlayerChange(false)
                        onUseNewMiniPlayerDesignChange(false)
                    }
                    MiniPlayerDesignOption.NEW -> {
                        onUseAppleMiniPlayerChange(false)
                        onUseNewMiniPlayerDesignChange(true)
                    }
                    MiniPlayerDesignOption.APPLE -> {
                        onUseAppleMiniPlayerChange(true)
                        onUseNewMiniPlayerDesignChange(false)
                    }
                }
                showMiniPlayerDesignDialog = false
            },
            title = stringResource(R.string.mini_player),
            current = currentMiniPlayerDesign,
            values = MiniPlayerDesignOption.entries,
            valueText = {
                when (it) {
                    MiniPlayerDesignOption.CLASSIC -> stringResource(R.string.classic_mini_player)
                    MiniPlayerDesignOption.NEW -> stringResource(R.string.new_mini_player_design)
                    MiniPlayerDesignOption.APPLE -> stringResource(R.string.apple_mini_player_design)
                }
            },
        )
    }

    if (showMiniPlayerBackgroundSheet) {
        MiniPlayerBackgroundStyleSheet(
            current = miniPlayerBackground,
            values = availableMiniPlayerBackgroundStyles,
            onSelect = {
                onMiniPlayerBackgroundChange(it)
                showMiniPlayerBackgroundSheet = false
            },
            onDismiss = { showMiniPlayerBackgroundSheet = false },
        )
    }

    if (showButtonOrderSheet) {
        MiniPlayerButtonReorderSheet(
            currentOrder = parseMiniPlayerButtonOrder(buttonOrderRaw),
            enabledMap = mapOf(
                MiniPlayerActionButton.PREVIOUS to showPrevious,
                MiniPlayerActionButton.PLAY_PAUSE to showPlayPause,
                MiniPlayerActionButton.NEXT to showNext,
                MiniPlayerActionButton.FAVORITE to showFavorite,
                MiniPlayerActionButton.CAST to showCast,
                MiniPlayerActionButton.OUTPUT to showOutput,
                MiniPlayerActionButton.ADD_TO_PLAYLIST to showAddToPlaylist,
            ),
            onOrderChanged = { newOrder ->
                onButtonOrderChange(serializeMiniPlayerButtonOrder(newOrder))
            },
            onDismiss = { showButtonOrderSheet = false },
        )
    }

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.mini_player),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.nav_bar),
                    title = { Text(stringResource(R.string.mini_player)) },
                    searchKey = R.string.mini_player,
                    description = {
                        Text(
                            when (currentMiniPlayerDesign) {
                                MiniPlayerDesignOption.CLASSIC -> stringResource(R.string.classic_mini_player)
                                MiniPlayerDesignOption.NEW -> stringResource(R.string.new_mini_player_design)
                                MiniPlayerDesignOption.APPLE -> stringResource(R.string.apple_mini_player_design)
                            }
                        )
                    },
                    onClick = { showMiniPlayerDesignDialog = true },
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.miniplayer_background_style)) },
                    searchKey = R.string.miniplayer_background_style,
                    description = { Text(playerBackgroundStyleLabel(miniPlayerBackground)) },
                    enabled = !frostedMiniPlayer,
                    onClick = if (!frostedMiniPlayer) ({ showMiniPlayerBackgroundSheet = true }) else null,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.sparks,
                    titleRes = R.string.mini_player_morphing_artwork,
                    descRes = R.string.mini_player_morphing_artwork_desc,
                    checked = morphingArtwork,
                    onCheckedChange = onMorphingArtworkChange,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.contrast,
                    titleRes = R.string.pure_black_mini_player,
                    descRes = null,
                    checked = pureBlackMiniPlayer,
                    onCheckedChange = onPureBlackMiniPlayerChange,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.blur_on,
                    titleRes = R.string.frosted_miniplayer,
                    descRes = R.string.frosted_miniplayer_desc,
                    checked = frostedMiniPlayer,
                    onCheckedChange = onFrostedMiniPlayerChange,
                ),
            ),
        )

        Spacer(modifier = Modifier.height(24.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.mini_player_buttons_section),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.drag_handle),
                    title = { Text(stringResource(R.string.mini_player_reorder_buttons)) },
                    searchKey = R.string.mini_player_reorder_buttons,
                    description = { Text(stringResource(R.string.mini_player_reorder_buttons_desc)) },
                    onClick = { showButtonOrderSheet = true },
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.play,
                    titleRes = R.string.mini_player_btn_play_pause,
                    descRes = R.string.mini_player_btn_play_pause_desc,
                    checked = showPlayPause,
                    onCheckedChange = onShowPlayPauseChange,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.skip_previous,
                    titleRes = R.string.mini_player_btn_previous,
                    descRes = null,
                    checked = showPrevious,
                    onCheckedChange = onShowPreviousChange,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.skip_next,
                    titleRes = R.string.mini_player_btn_next,
                    descRes = null,
                    checked = showNext,
                    onCheckedChange = onShowNextChange,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.favorite,
                    titleRes = R.string.mini_player_btn_favorite,
                    descRes = null,
                    checked = showFavorite,
                    onCheckedChange = onShowFavoriteChange,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.cast,
                    titleRes = R.string.mini_player_btn_cast,
                    descRes = null,
                    checked = showCast,
                    onCheckedChange = onShowCastChange,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.headphones,
                    titleRes = R.string.mini_player_btn_output,
                    descRes = null,
                    checked = showOutput,
                    onCheckedChange = onShowOutputChange,
                ),
                miniPlayerSwitchItem(
                    iconRes = R.drawable.playlist_add,
                    titleRes = R.string.mini_player_btn_add_to_playlist,
                    descRes = null,
                    checked = showAddToPlaylist,
                    onCheckedChange = onShowAddToPlaylistChange,
                ),
            ),
        )

        Spacer(modifier = Modifier.height(24.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.mini_player)) },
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
        scrollBehavior = scrollBehavior,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniPlayerButtonReorderSheet(
    currentOrder: List<MiniPlayerActionButton>,
    enabledMap: Map<MiniPlayerActionButton, Boolean>,
    onOrderChanged: (List<MiniPlayerActionButton>) -> Unit,
    onDismiss: () -> Unit,
) {
    val isPureBlack = LocalPureBlack.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val orderedButtons = remember { mutableStateListOf<MiniPlayerActionButton>().apply { addAll(currentOrder) } }
    val lazyListState = rememberLazyListState()
    var hasDragged by remember { mutableStateOf(false) }

    val reorderableState = rememberReorderableLazyListState(lazyListState = lazyListState) { from, to ->
        val moved = orderedButtons.removeAt(from.index)
        orderedButtons.add(to.index, moved)
        hasDragged = true
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging && hasDragged) {
            onOrderChanged(orderedButtons.toList())
            hasDragged = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onOrderChanged(orderedButtons.toList())
            onDismiss()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f))
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.mini_player_reorder_buttons),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.mini_player_reorder_buttons_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
            ) {
                itemsIndexed(
                    items = orderedButtons,
                    key = { _, item -> item.key },
                ) { index, button ->
                    val isEnabled = enabledMap[button] == true
                    val shape = listItemShape(index, orderedButtons.size)
                    ReorderableItem(
                        state = reorderableState,
                        key = button.key,
                    ) { isDragging ->
                        Surface(
                            shape = shape,
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isDragging -> MaterialTheme.colorScheme.primary
                                                isEnabled -> MaterialTheme.colorScheme.secondaryContainer
                                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(miniPlayerActionIconRes(button)),
                                        contentDescription = null,
                                        tint = when {
                                            isDragging -> MaterialTheme.colorScheme.onPrimary
                                            isEnabled -> MaterialTheme.colorScheme.onSecondaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                Text(
                                    text = stringResource(miniPlayerActionLabelRes(button)),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when {
                                        isDragging -> MaterialTheme.colorScheme.onPrimaryContainer
                                        isEnabled -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )

                                M3IconButton(
                                    onClick = {},
                                    modifier = Modifier.draggableHandle(),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.drag_handle),
                                        contentDescription = null,
                                        tint = if (isDragging) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = {
                        onOrderChanged(orderedButtons.toList())
                        onDismiss()
                    },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

private fun miniPlayerActionIconRes(button: MiniPlayerActionButton): Int = when (button) {
    MiniPlayerActionButton.CAST -> R.drawable.cast
    MiniPlayerActionButton.OUTPUT -> R.drawable.headphones
    MiniPlayerActionButton.ADD_TO_PLAYLIST -> R.drawable.playlist_add
    MiniPlayerActionButton.PREVIOUS -> R.drawable.skip_previous
    MiniPlayerActionButton.PLAY_PAUSE -> R.drawable.play
    MiniPlayerActionButton.NEXT -> R.drawable.skip_next
    MiniPlayerActionButton.FAVORITE -> R.drawable.favorite
}

private fun miniPlayerActionLabelRes(button: MiniPlayerActionButton): Int = when (button) {
    MiniPlayerActionButton.CAST -> R.string.mini_player_btn_cast
    MiniPlayerActionButton.OUTPUT -> R.string.mini_player_btn_output
    MiniPlayerActionButton.ADD_TO_PLAYLIST -> R.string.mini_player_btn_add_to_playlist
    MiniPlayerActionButton.PREVIOUS -> R.string.mini_player_btn_previous
    MiniPlayerActionButton.PLAY_PAUSE -> R.string.mini_player_btn_play_pause
    MiniPlayerActionButton.NEXT -> R.string.mini_player_btn_next
    MiniPlayerActionButton.FAVORITE -> R.string.mini_player_btn_favorite
}

@Composable
private fun miniPlayerSwitchItem(
    iconRes: Int,
    titleRes: Int,
    descRes: Int?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
): Material3SettingsItem = Material3SettingsItem(
    icon = painterResource(iconRes),
    title = { Text(stringResource(titleRes)) },
    searchKey = titleRes,
    description = descRes?.let { { Text(stringResource(it)) } },
    trailingContent = {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = {
                Icon(
                    painter = painterResource(id = if (checked) R.drawable.check else R.drawable.close),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            },
        )
    },
    onClick = { onCheckedChange(!checked) },
)
