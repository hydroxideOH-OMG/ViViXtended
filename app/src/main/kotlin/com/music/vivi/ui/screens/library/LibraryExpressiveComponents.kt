/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.vivi.R
import com.music.vivi.constants.MixSortType
import com.music.vivi.ui.component.SortDropdownMenu
import com.music.vivi.ui.theme.LocalPureBlack
import com.music.vivi.ui.utils.rememberReducedMotion
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveLibraryFilterStrip(
    activeFilter: LibraryFilterType,
    onFilterSelected: (LibraryFilterType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val isPureBlack = LocalPureBlack.current
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val cornerSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val entries = LibraryFilterType.entries

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        entries.forEachIndexed { index, filterType ->
            val isSelected = activeFilter == filterType
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val baseWeight = when (filterType) {
                LibraryFilterType.ALL -> 0.78f
                LibraryFilterType.ARTIST -> 0.96f
                LibraryFilterType.ALBUM -> 0.96f
                LibraryFilterType.PLAYLIST -> 1.14f
            }
            val targetWeight = if (isSelected) baseWeight + 0.30f else baseWeight
            val animatedWeight by animateFloatAsState(
                targetValue = targetWeight,
                animationSpec = spatialSpec,
                label = "filter_weight_${filterType.name}",
            )

            val scale by animateFloatAsState(
                targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
                animationSpec = spatialSpec,
                label = "filter_scale_${filterType.name}",
            )

            val startRadius by animateDpAsState(
                targetValue = if (isSelected || index == 0) 24.dp else 8.dp,
                animationSpec = cornerSpatialSpec,
                label = "filter_start_radius_${filterType.name}",
            )
            val endRadius by animateDpAsState(
                targetValue = if (isSelected || index == entries.lastIndex) 24.dp else 8.dp,
                animationSpec = cornerSpatialSpec,
                label = "filter_end_radius_${filterType.name}",
            )

            val containerColor by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    isPureBlack -> MaterialTheme.colorScheme.surfaceContainerLow
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = effectsSpec,
                label = "filter_bg_${filterType.name}",
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = effectsSpec,
                label = "filter_fg_${filterType.name}",
            )

            val pillShape = RoundedCornerShape(
                topStart = startRadius,
                bottomStart = startRadius,
                topEnd = endRadius,
                bottomEnd = endRadius,
            )

            val iconRes = when (filterType) {
                LibraryFilterType.ALL -> R.drawable.library_music
                LibraryFilterType.ARTIST -> R.drawable.artist
                LibraryFilterType.ALBUM -> R.drawable.album
                LibraryFilterType.PLAYLIST -> R.drawable.queue_music
            }
            val labelText = when (filterType) {
                LibraryFilterType.ALL -> stringResource(R.string.all)
                LibraryFilterType.ARTIST -> stringResource(R.string.artists)
                LibraryFilterType.ALBUM -> stringResource(R.string.albums)
                LibraryFilterType.PLAYLIST -> stringResource(R.string.playlists)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(if (reducedMotion) targetWeight else animatedWeight)
                    .heightIn(min = 48.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(pillShape)
                    .background(containerColor)
                    .semantics {
                        selected = isSelected
                    }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        role = Role.Tab,
                        onClick = {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFilterSelected(filterType)
                            }
                        },
                    )
                    .padding(horizontal = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
                        exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                    }
                    Text(
                        text = labelText,
                        style = if (isSelected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveLibraryCommandBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortType: MixSortType,
    sortDescending: Boolean,
    onSortTypeChange: (MixSortType) -> Unit,
    onSortDescendingChange: (Boolean) -> Unit,
    isGridView: Boolean,
    onToggleGridView: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val isPureBlack = LocalPureBlack.current
    val surfaceFill = if (isPureBlack) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val hasQuery = searchQuery.isNotEmpty()
    val searchContainerColor by animateColorAsState(
        targetValue = if (hasQuery) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            surfaceFill
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "search_container_color",
    )

    val toggleInteractionSource = remember { MutableInteractionSource() }
    val togglePressed by toggleInteractionSource.collectIsPressedAsState()
    val toggleScale by animateFloatAsState(
        targetValue = if (togglePressed && !reducedMotion) 0.94f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "view_toggle_scale",
    )
    val toggleStartCorner by animateDpAsState(
        targetValue = if (isGridView) 8.dp else 18.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "view_toggle_corner",
    )
    val toggleContainerColor by animateColorAsState(
        targetValue = if (isGridView) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "view_toggle_bg",
    )
    val toggleContentColor by animateColorAsState(
        targetValue = if (isGridView) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "view_toggle_fg",
    )

    val searchShape = RoundedCornerShape(
        topStart = 25.dp,
        bottomStart = 25.dp,
        topEnd = 8.dp,
        bottomEnd = 8.dp,
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .clip(searchShape)
                .background(searchContainerColor)
                .then(
                    if (hasQuery) {
                        Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            shape = searchShape,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(start = 16.dp, end = 6.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.search),
                contentDescription = null,
                tint = if (hasQuery) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(
                visible = hasQuery,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally(),
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSearchQueryChange("")
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = stringResource(R.string.clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(surfaceFill),
        ) {
            SortDropdownMenu(
                sortType = sortType,
                sortDescending = sortDescending,
                onSortTypeChange = onSortTypeChange,
                onSortDescendingChange = onSortDescendingChange,
                sortTypeText = { t ->
                    when (t) {
                        MixSortType.CREATE_DATE -> R.string.sort_by_create_date
                        MixSortType.LAST_UPDATED -> R.string.sort_by_last_updated
                        MixSortType.NAME -> R.string.sort_by_name
                    }
                },
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .graphicsLayer {
                    scaleX = toggleScale
                    scaleY = toggleScale
                }
                .clip(
                    RoundedCornerShape(
                        topStart = toggleStartCorner,
                        bottomStart = toggleStartCorner,
                        topEnd = 25.dp,
                        bottomEnd = 25.dp,
                    )
                )
                .background(toggleContainerColor)
                .clickable(
                    interactionSource = toggleInteractionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleGridView()
                    },
                ),
        ) {
            Crossfade(
                targetState = isGridView,
                animationSpec = tween(180),
                label = "view_mode_icon",
            ) { grid ->
                Icon(
                    painter = painterResource(if (grid) R.drawable.grid_view else R.drawable.list),
                    contentDescription = stringResource(R.string.library_toggle_view),
                    tint = toggleContentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveBentoSurface(
    shape: Shape,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "bento_card_scale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveLibraryHeroBento(
    showLiked: Boolean,
    showDownloaded: Boolean,
    showTop: Boolean,
    showCached: Boolean,
    likedCount: Int,
    downloadedCount: Int,
    topCount: Int,
    cachedCount: Int,
    topSize: Int,
    recentLikedThumbnails: List<String>,
    onLikedClick: () -> Unit,
    onDownloadedClick: () -> Unit,
    onTopClick: () -> Unit,
    onCachedClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPureBlack = LocalPureBlack.current
    val primaryTileBg = if (isPureBlack) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val secondaryTileBg = if (isPureBlack) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val hasRightStack = showDownloaded || showTop
    val hasTopRow = showLiked || hasRightStack

    val cloverShape = MaterialShapes.Clover4Leaf.toShape()
    val cookie9Shape = MaterialShapes.Cookie9Sided.toShape()
    val sunnyShape = MaterialShapes.Sunny.toShape()
    val cookie12Shape = MaterialShapes.Cookie12Sided.toShape()

    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        if (hasTopRow) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (showLiked) {
                    val likedShape = RoundedCornerShape(
                        topStart = 24.dp,
                        topEnd = if (!hasRightStack) 24.dp else 6.dp,
                        bottomStart = if (!showCached) 24.dp else 6.dp,
                        bottomEnd = if (!showCached && !hasRightStack) 24.dp else 6.dp,
                    )
                    val likedHeight = if (hasRightStack) 144.dp else 100.dp

                    var currentThumbIndex by remember { mutableIntStateOf(0) }
                    LaunchedEffect(recentLikedThumbnails) {
                        currentThumbIndex = 0
                        if (recentLikedThumbnails.size > 1) {
                            while (true) {
                                delay(3500L)
                                currentThumbIndex = (currentThumbIndex + 1) % recentLikedThumbnails.size
                            }
                        }
                    }

                    ExpressiveBentoSurface(
                        shape = likedShape,
                        backgroundColor = primaryTileBg,
                        onClick = onLikedClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(likedHeight),
                    ) {
                        if (recentLikedThumbnails.isNotEmpty()) {
                            Crossfade(
                                targetState = recentLikedThumbnails[currentThumbIndex % recentLikedThumbnails.size],
                                animationSpec = tween(900),
                                label = "liked_hero_bg",
                                modifier = Modifier.fillMaxSize(),
                            ) { url ->
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alpha = if (isPureBlack) 0.16f else 0.18f,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                primaryTileBg.copy(alpha = 0.55f),
                                                primaryTileBg.copy(alpha = 0.92f),
                                            )
                                        )
                                    )
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                                                primaryTileBg,
                                            )
                                        )
                                    )
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(cloverShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.favorite),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                if (recentLikedThumbnails.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    ) {
                                        Crossfade(
                                            targetState = recentLikedThumbnails[currentThumbIndex % recentLikedThumbnails.size],
                                            animationSpec = tween(900),
                                            label = "liked_thumb_preview",
                                        ) { url ->
                                            AsyncImage(
                                                model = url,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.liked),
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = pluralStringResource(R.plurals.n_song, likedCount, likedCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (hasRightStack) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (showDownloaded) {
                            val downloadedShape = RoundedCornerShape(
                                topStart = if (!showLiked) 24.dp else 6.dp,
                                topEnd = 24.dp,
                                bottomStart = if (!showTop && !showCached && !showLiked) 24.dp else 6.dp,
                                bottomEnd = if (!showTop && !showCached) 24.dp else 6.dp,
                            )
                            val downloadedHeight = when {
                                showLiked && showTop -> 70.5.dp
                                showLiked -> 144.dp
                                else -> 68.dp
                            }

                            ExpressiveBentoSurface(
                                shape = downloadedShape,
                                backgroundColor = primaryTileBg,
                                onClick = onDownloadedClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(downloadedHeight),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(cookie9Shape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.offline),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.offline),
                                            style = MaterialTheme.typography.titleSmallEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.n_song,
                                                downloadedCount,
                                                downloadedCount,
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        if (showTop) {
                            val topShape = RoundedCornerShape(
                                topStart = if (!showLiked && !showDownloaded) 24.dp else 6.dp,
                                topEnd = if (!showDownloaded) 24.dp else 6.dp,
                                bottomStart = if (!showCached && !showLiked) 24.dp else 6.dp,
                                bottomEnd = if (!showCached) 24.dp else 6.dp,
                            )
                            val topHeight = when {
                                showLiked && showDownloaded -> 70.5.dp
                                showLiked -> 144.dp
                                else -> 68.dp
                            }

                            ExpressiveBentoSurface(
                                shape = topShape,
                                backgroundColor = primaryTileBg,
                                onClick = onTopClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(topHeight),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(sunnyShape)
                                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.trending_up),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.my_top)} $topSize",
                                            style = MaterialTheme.typography.titleSmallEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = pluralStringResource(R.plurals.n_song, topCount, topCount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCached) {
            val cachedShape = RoundedCornerShape(
                topStart = if (!hasTopRow) 24.dp else 6.dp,
                topEnd = if (!hasTopRow) 24.dp else 6.dp,
                bottomStart = 24.dp,
                bottomEnd = 24.dp,
            )

            ExpressiveBentoSurface(
                shape = cachedShape,
                backgroundColor = secondaryTileBg,
                onClick = onCachedClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(cookie12Shape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.cached),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.cached_playlist),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = pluralStringResource(R.plurals.n_song, cachedCount, cachedCount),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveLibrarySectionHeader(
    title: String,
    count: Int,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val isPureBlack = LocalPureBlack.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.95f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "section_pill_scale",
    )

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeeAllClick()
                    },
                )
                .padding(vertical = 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (isPureBlack) MaterialTheme.colorScheme.surfaceContainerLow
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.navigate_next),
                        contentDescription = stringResource(R.string.library_see_all, title),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
