/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.constants.AppFont
import com.music.vivi.constants.DefaultOpenTabKey
import com.music.vivi.constants.DensityScale
import com.music.vivi.constants.DensityScaleKey
import com.music.vivi.constants.EnableHighRefreshRateKey
import com.music.vivi.constants.EnableLandscapeScalingKey
import com.music.vivi.constants.EnableSettingsPopupKey
import com.music.vivi.constants.ExpressiveSongAlbumImageKey
import com.music.vivi.constants.FloatingNavBarKey
import com.music.vivi.constants.FrostedBarsKey
import com.music.vivi.constants.GridItemSize
import com.music.vivi.constants.GridItemsSizeKey
import com.music.vivi.constants.ListenTogetherInTopBarKey
import com.music.vivi.constants.PillTopBarKey
import com.music.vivi.constants.SelectedFontKey
import com.music.vivi.constants.ShowCachedPlaylistKey
import com.music.vivi.constants.ShowDownloadedPlaylistKey
import com.music.vivi.constants.ShowLikedPlaylistKey
import com.music.vivi.constants.ShowTopPlaylistKey
import com.music.vivi.constants.SlimNavBarKey
import com.music.vivi.constants.SwipeToRemoveSongKey
import com.music.vivi.constants.SwipeToSongKey
import com.music.vivi.constants.UseExpressiveAlbumDesignKey
import com.music.vivi.constants.ViViXDefaults
import com.music.vivi.ui.component.EnumDialog
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    activity: Activity,
    snackbarHostState: SnackbarHostState,
) {
    val (selectedFontValue) = rememberPreference(
        SelectedFontKey,
        defaultValue = ViViXDefaults.DEFAULT_FONT.value,
    )
    val (enableSettingsPopup, onEnableSettingsPopupChange) = rememberPreference(
        EnableSettingsPopupKey,
        defaultValue = true,
    )
    val (enableHighRefreshRate, onEnableHighRefreshRateChange) = rememberPreference(
        EnableHighRefreshRateKey,
        defaultValue = true,
    )
    val (useExpressiveAlbumDesign, onUseExpressiveAlbumDesignChange) = rememberPreference(
        UseExpressiveAlbumDesignKey,
        defaultValue = true,
    )
    val (expressiveSongAlbumImage, onExpressiveSongAlbumImageChange) = rememberPreference(
        ExpressiveSongAlbumImageKey,
        defaultValue = false,
    )
    val (defaultOpenTab, onDefaultOpenTabChange) = rememberEnumPreference(
        DefaultOpenTabKey,
        defaultValue = NavigationTab.HOME,
    )
    val (gridItemSize, onGridItemSizeChange) = rememberEnumPreference(
        GridItemsSizeKey,
        defaultValue = GridItemSize.SMALL,
    )
    val (pillTopBar, onPillTopBarChange) = rememberPreference(
        PillTopBarKey,
        defaultValue = false,
    )
    val (slimNav, onSlimNavChange) = rememberPreference(
        SlimNavBarKey,
        defaultValue = false,
    )
    val (floatingNavBar, onFloatingNavBarChange) = rememberPreference(
        FloatingNavBarKey,
        defaultValue = ViViXDefaults.FLOATING_NAV_BAR,
    )
    val (frostedNavBar, onFrostedNavBarChange) = rememberPreference(
        FrostedBarsKey,
        defaultValue = true,
    )
    val (densityScale, onDensityScaleChange) = rememberPreference(DensityScaleKey, defaultValue = 1.0f)
    val (enableLandscapeScaling, onEnableLandscapeScalingChange) = rememberPreference(
        EnableLandscapeScalingKey,
        defaultValue = true,
    )
    val (listenTogetherInTopBar, onListenTogetherInTopBarChange) = rememberPreference(
        ListenTogetherInTopBarKey,
        defaultValue = true,
    )
    val (swipeToSong, onSwipeToSongChange) = rememberPreference(
        SwipeToSongKey,
        defaultValue = false,
    )
    val (swipeToRemoveSong, onSwipeToRemoveSongChange) = rememberPreference(
        SwipeToRemoveSongKey,
        defaultValue = false,
    )
    val (showLikedPlaylist, onShowLikedPlaylistChange) = rememberPreference(ShowLikedPlaylistKey, defaultValue = true)
    val (showDownloadedPlaylist, onShowDownloadedPlaylistChange) = rememberPreference(ShowDownloadedPlaylistKey, defaultValue = true)
    val (showTopPlaylist, onShowTopPlaylistChange) = rememberPreference(ShowTopPlaylistKey, defaultValue = true)
    val (showCachedPlaylist, onShowCachedPlaylistChange) = rememberPreference(ShowCachedPlaylistKey, defaultValue = true)

    var showDefaultOpenTabDialog by rememberSaveable { mutableStateOf(false) }
    var showGridSizeDialog by rememberSaveable { mutableStateOf(false) }
    var showDensityScaleDialog by rememberSaveable { mutableStateOf(false) }

    if (showDefaultOpenTabDialog) {
        EnumDialog(
            onDismiss = { showDefaultOpenTabDialog = false },
            onSelect = {
                onDefaultOpenTabChange(it)
                showDefaultOpenTabDialog = false
            },
            title = stringResource(R.string.default_open_tab),
            current = defaultOpenTab,
            values = NavigationTab.entries,
            valueText = {
                when (it) {
                    NavigationTab.HOME -> stringResource(R.string.home)
                    NavigationTab.SEARCH -> stringResource(R.string.search)
                    NavigationTab.LIBRARY -> stringResource(R.string.filter_library)
                }
            },
        )
    }

    if (showGridSizeDialog) {
        EnumDialog(
            onDismiss = { showGridSizeDialog = false },
            onSelect = {
                onGridItemSizeChange(it)
                showGridSizeDialog = false
            },
            title = stringResource(R.string.grid_cell_size),
            current = gridItemSize,
            values = GridItemSize.entries,
            valueText = {
                when (it) {
                    GridItemSize.BIG -> stringResource(R.string.big)
                    GridItemSize.SMALL -> stringResource(R.string.small)
                }
            },
        )
    }

    if (showDensityScaleDialog) {
        EnumDialog(
            onDismiss = { showDensityScaleDialog = false },
            onSelect = { scale ->
                onDensityScaleChange(scale.value)
                showDensityScaleDialog = false
            },
            title = stringResource(R.string.display_density),
            current = DensityScale.fromValue(densityScale),
            values = DensityScale.entries,
            valueText = { stringResource(densityScaleLabelRes(it)) },
        )
    }

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ExpressiveSettingGroup(
            title = stringResource(R.string.theme),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.theme)) },
                    searchKey = R.string.theme,
                    onClick = { navController.navigate("settings/appearance/theme") },
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.alphabet_cyrillic),
                    title = { Text(stringResource(R.string.app_font)) },
                    searchKey = R.string.app_font,
                    description = {
                        val fontLabel = when (AppFont.fromValue(selectedFontValue)) {
                            AppFont.GOOGLE_SANS_FLEX -> stringResource(R.string.font_google_sans_flex)
                            AppFont.POPPINS -> stringResource(R.string.font_poppins)
                            AppFont.SYSTEM -> stringResource(R.string.font_system)
                            AppFont.OUTFIT -> stringResource(R.string.font_outfit)
                            AppFont.PLUS_JAKARTA_SANS -> stringResource(R.string.font_plus_jakarta_sans)
                            AppFont.CUSTOM -> stringResource(R.string.font_custom)
                        }
                        Text(fontLabel)
                    },
                    onClick = { navController.navigate("settings/appearance/font") },
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.speed,
                    titleRes = R.string.enable_high_refresh_rate,
                    descRes = R.string.enable_high_refresh_rate_desc,
                    checked = enableHighRefreshRate,
                    onCheckedChange = onEnableHighRefreshRateChange,
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.settings,
                    titleRes = R.string.enable_settings_dropdown,
                    descRes = R.string.enable_settings_dropdown_desc,
                    checked = enableSettingsPopup,
                    onCheckedChange = onEnableSettingsPopupChange,
                ),
            ),
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Dedicated subtabs for Mini Player & Player appearance
        ExpressiveSettingGroup(
            title = stringResource(R.string.player),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.nav_bar),
                    title = { Text(stringResource(R.string.mini_player)) },
                    searchKey = R.string.mini_player,
                    description = { Text(stringResource(R.string.mini_player_settings_desc)) },
                    onClick = { navController.navigate("settings/appearance/mini_player") },
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.play),
                    title = { Text(stringResource(R.string.player)) },
                    searchKey = R.string.player_design,
                    description = { Text(stringResource(R.string.player_appearance_settings_desc)) },
                    onClick = { navController.navigate("settings/appearance/player") },
                ),
            ),
        )

        Spacer(modifier = Modifier.height(24.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.top_bar_and_navigation),
            items = listOf(
                appearanceSwitchItem(
                    iconRes = R.drawable.sparks,
                    titleRes = R.string.pill_top_bar,
                    descRes = R.string.pill_top_bar_desc,
                    checked = pillTopBar,
                    onCheckedChange = onPillTopBarChange,
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.group_outlined,
                    titleRes = R.string.listen_together_in_top_bar,
                    descRes = R.string.listen_together_in_top_bar_desc,
                    checked = listenTogetherInTopBar,
                    onCheckedChange = onListenTogetherInTopBarChange,
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.nav_bar),
                    title = { Text(stringResource(R.string.default_open_tab)) },
                    searchKey = R.string.default_open_tab,
                    description = {
                        Text(
                            when (defaultOpenTab) {
                                NavigationTab.HOME -> stringResource(R.string.home)
                                NavigationTab.SEARCH -> stringResource(R.string.search)
                                NavigationTab.LIBRARY -> stringResource(R.string.filter_library)
                            }
                        )
                    },
                    onClick = { showDefaultOpenTabDialog = true },
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.nav_bar,
                    titleRes = R.string.slim_navbar,
                    descRes = null,
                    checked = slimNav,
                    onCheckedChange = onSlimNavChange,
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.nav_bar,
                    titleRes = R.string.floating_navbar,
                    descRes = R.string.floating_navbar_desc,
                    checked = floatingNavBar,
                    onCheckedChange = onFloatingNavBarChange,
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.blur_on,
                    titleRes = R.string.frosted_navbar,
                    descRes = R.string.frosted_navbar_desc,
                    checked = frostedNavBar,
                    onCheckedChange = onFrostedNavBarChange,
                ),
            ),
        )

        Spacer(modifier = Modifier.height(24.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.album_settings),
            items = buildList {
                add(
                    appearanceSwitchItem(
                        iconRes = R.drawable.album,
                        titleRes = R.string.use_expressive_album_design,
                        descRes = R.string.use_expressive_album_design_desc,
                        checked = useExpressiveAlbumDesign,
                        onCheckedChange = onUseExpressiveAlbumDesignChange,
                    )
                )
                if (useExpressiveAlbumDesign) {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.image),
                            title = { Text(stringResource(R.string.show_song_thumbnail_in_list)) },
                            searchKey = R.string.show_song_thumbnail_in_list,
                            description = { Text(stringResource(R.string.show_song_thumbnail_in_list_desc)) },
                            trailingContent = {
                                Checkbox(
                                    checked = expressiveSongAlbumImage,
                                    onCheckedChange = onExpressiveSongAlbumImageChange,
                                )
                            },
                            onClick = { onExpressiveSongAlbumImageChange(!expressiveSongAlbumImage) },
                        )
                    )
                }
            },
        )

        Spacer(modifier = Modifier.height(24.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.misc),
            items = listOf(
                appearanceSwitchItem(
                    iconRes = R.drawable.swipe,
                    titleRes = R.string.swipe_song_to_add,
                    descRes = null,
                    checked = swipeToSong,
                    onCheckedChange = onSwipeToSongChange,
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.swipe,
                    titleRes = R.string.swipe_song_to_remove,
                    descRes = null,
                    checked = swipeToRemoveSong,
                    onCheckedChange = onSwipeToRemoveSongChange,
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.grid_view),
                    title = { Text(stringResource(R.string.grid_cell_size)) },
                    searchKey = R.string.grid_cell_size,
                    description = {
                        Text(
                            when (gridItemSize) {
                                GridItemSize.BIG -> stringResource(R.string.big)
                                GridItemSize.SMALL -> stringResource(R.string.small)
                            }
                        )
                    },
                    onClick = { showGridSizeDialog = true },
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.grid_view),
                    title = { Text(stringResource(R.string.display_density)) },
                    searchKey = R.string.display_density,
                    description = {
                        Text(stringResource(densityScaleLabelRes(DensityScale.fromValue(densityScale))))
                    },
                    onClick = { showDensityScaleDialog = true },
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.grid_view,
                    titleRes = R.string.enable_landscape_scaling,
                    descRes = R.string.enable_landscape_scaling_desc,
                    checked = enableLandscapeScaling,
                    onCheckedChange = onEnableLandscapeScalingChange,
                ),
            ),
        )

        Spacer(modifier = Modifier.height(24.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.auto_playlists),
            items = listOf(
                appearanceSwitchItem(
                    iconRes = R.drawable.favorite,
                    titleRes = R.string.show_liked_playlist,
                    descRes = null,
                    checked = showLikedPlaylist,
                    onCheckedChange = onShowLikedPlaylistChange,
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.offline,
                    titleRes = R.string.show_downloaded_playlist,
                    descRes = null,
                    checked = showDownloadedPlaylist,
                    onCheckedChange = onShowDownloadedPlaylistChange,
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.trending_up,
                    titleRes = R.string.show_top_playlist,
                    descRes = null,
                    checked = showTopPlaylist,
                    onCheckedChange = onShowTopPlaylistChange,
                ),
                appearanceSwitchItem(
                    iconRes = R.drawable.cached,
                    titleRes = R.string.show_cached_playlist,
                    descRes = null,
                    checked = showCachedPlaylist,
                    onCheckedChange = onShowCachedPlaylistChange,
                ),
            ),
        )

        Spacer(modifier = Modifier.height(24.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.appearance)) },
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

@Composable
private fun appearanceSwitchItem(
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

enum class DarkMode {
    ON,
    OFF,
    AUTO,
}

enum class NavigationTab {
    HOME,
    SEARCH,
    LIBRARY,
}

enum class LyricsPosition {
    LEFT,
    CENTER,
    RIGHT,
}

enum class PlayerTextAlignment {
    SIDED,
    CENTER,
}

enum class PlayerDesignOption {
    CLASSIC,
    NEW,
}

enum class MiniPlayerDesignOption {
    CLASSIC,
    NEW,
    APPLE,
}

private fun densityScaleLabelRes(scale: DensityScale): Int =
    when (scale) {
        DensityScale.EXTRA_LARGE -> R.string.density_extra_large
        DensityScale.LARGE -> R.string.density_large
        DensityScale.SLIGHTLY_LARGE -> R.string.density_slightly_large
        DensityScale.NATIVE -> R.string.density_native
        DensityScale.SLIGHTLY_COMPACT -> R.string.density_slightly_compact
        DensityScale.COMPACT -> R.string.density_compact
        DensityScale.VERY_COMPACT -> R.string.density_very_compact
        DensityScale.ULTRA_COMPACT -> R.string.density_ultra_compact
    }
