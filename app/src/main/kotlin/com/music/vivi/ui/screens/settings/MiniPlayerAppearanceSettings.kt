/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.constants.FrostedMiniPlayerKey
import com.music.vivi.constants.MiniPlayerBackgroundStyleKey
import com.music.vivi.constants.MiniPlayerMorphingArtworkKey
import com.music.vivi.constants.MiniPlayerShowAddToPlaylistKey
import com.music.vivi.constants.MiniPlayerShowCastKey
import com.music.vivi.constants.MiniPlayerShowFavoriteKey
import com.music.vivi.constants.MiniPlayerShowNextKey
import com.music.vivi.constants.MiniPlayerShowOutputKey
import com.music.vivi.constants.MiniPlayerShowPreviousKey
import com.music.vivi.constants.PlayerBackgroundStyle
import com.music.vivi.constants.PureBlackKey
import com.music.vivi.constants.PureBlackMiniPlayerKey
import com.music.vivi.constants.UseAppleMiniPlayerKey
import com.music.vivi.constants.UseNewMiniPlayerDesignKey
import com.music.vivi.constants.ViViXDefaults
import com.music.vivi.ui.component.EnumDialog
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.component.MiniPlayerBackgroundStyleSheet
import com.music.vivi.ui.component.playerBackgroundStyleLabel
import com.music.vivi.ui.component.rememberMorphingArtworkShape
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MiniPlayerAppearanceSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)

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

    // Visible Mini Player buttons
    val (showPrevious, onShowPreviousChange) = rememberPreference(MiniPlayerShowPreviousKey, defaultValue = false)
    val (showNext, onShowNextChange) = rememberPreference(MiniPlayerShowNextKey, defaultValue = true)
    val (showFavorite, onShowFavoriteChange) = rememberPreference(MiniPlayerShowFavoriteKey, defaultValue = true)
    val (showCast, onShowCastChange) = rememberPreference(MiniPlayerShowCastKey, defaultValue = false)
    val (showOutput, onShowOutputChange) = rememberPreference(MiniPlayerShowOutputKey, defaultValue = false)
    val (showAddToPlaylist, onShowAddToPlaylistChange) = rememberPreference(MiniPlayerShowAddToPlaylistKey, defaultValue = false)

    val availableMiniPlayerBackgroundStyles = remember {
        PlayerBackgroundStyle.entries.filter { it != PlayerBackgroundStyle.APPLE_MUSIC }
    }

    var showMiniPlayerDesignDialog by rememberSaveable { mutableStateOf(false) }
    var showMiniPlayerBackgroundSheet by rememberSaveable { mutableStateOf(false) }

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

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        // Live interactive M3E Mini Player preview reflecting current toggles
        Text(
            text = stringResource(R.string.mini_player_live_preview),
            style = MaterialTheme.typography.labelLargeEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, bottom = 10.dp, top = 4.dp),
        )

        MiniPlayerLivePreviewCard(
            pureBlack = pureBlack || pureBlackMiniPlayer,
            morphingArtwork = morphingArtwork,
            showPrevious = showPrevious,
            showNext = showNext,
            showFavorite = showFavorite,
            showCast = showCast,
            showOutput = showOutput,
            showAddToPlaylist = showAddToPlaylist,
        )

        Spacer(modifier = Modifier.height(24.dp))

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniPlayerLivePreviewCard(
    pureBlack: Boolean,
    morphingArtwork: Boolean,
    showPrevious: Boolean,
    showNext: Boolean,
    showFavorite: Boolean,
    showCast: Boolean,
    showOutput: Boolean,
    showAddToPlaylist: Boolean,
) {
    val artworkShape = rememberMorphingArtworkShape(
        enabled = morphingArtwork,
        isPlaying = true,
        fallbackShape = CircleShape,
    )
    val pillColor = if (pureBlack) Color(0xFF141414) else MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        shape = CircleShape,
        color = pillColor,
        tonalElevation = if (pureBlack) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(artworkShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary,
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.music_note),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Midnight Echoes",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Vivi Ensemble",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (showCast) MiniPreviewIconPill(R.drawable.cast)
                if (showOutput) MiniPreviewIconPill(R.drawable.headphones)
                if (showAddToPlaylist) MiniPreviewIconPill(R.drawable.playlist_add)
                if (showPrevious) MiniPreviewIconPill(R.drawable.skip_previous)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.pause),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (showNext) MiniPreviewIconPill(R.drawable.skip_next)
                if (showFavorite) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.favorite),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPreviewIconPill(iconRes: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.size(30.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
        }
    }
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
