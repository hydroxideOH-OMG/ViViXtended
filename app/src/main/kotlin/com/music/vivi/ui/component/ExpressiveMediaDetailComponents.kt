/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import android.os.Build
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.offline.Download
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.vivi.R
import com.music.vivi.ui.utils.nonBouncyLayoutSpec
import com.music.vivi.ui.utils.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val artworkAccentCache = LruCache<String, Color>(48)

private fun smootherstep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

/**
 * Extracts and caches a gentle artwork accent tint off the main thread for dissolving
 * full-bleed hero scrims into [MaterialTheme.colorScheme.background].
 */
@Composable
fun rememberArtworkAccentColor(
    imageUrl: String?,
    isDarkSurface: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
): Color? {
    val context = LocalContext.current
    val cacheKey = remember(imageUrl, isDarkSurface) {
        imageUrl?.let { "${if (isDarkSurface) "d" else "l"}:$it" }
    }
    var extractedColor by remember(cacheKey) {
        mutableStateOf(cacheKey?.let { artworkAccentCache.get(it) })
    }

    LaunchedEffect(cacheKey) {
        if (imageUrl.isNullOrBlank() || cacheKey == null) {
            extractedColor = null
            return@LaunchedEffect
        }
        artworkAccentCache.get(cacheKey)?.let { cached ->
            extractedColor = cached
            return@LaunchedEffect
        }
        val color = withContext(Dispatchers.IO) {
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .size(96, 96)
                .allowHardware(false)
                .build()
            val bitmap = runCatching {
                context.imageLoader.execute(request).image?.toBitmap()
            }.getOrNull() ?: return@withContext null

            withContext(Dispatchers.Default) {
                runCatching {
                    val palette = Palette.from(bitmap).clearFilters().generate()
                    val swatch = if (isDarkSurface) {
                        palette.darkMutedSwatch
                            ?: palette.darkVibrantSwatch
                            ?: palette.mutedSwatch
                            ?: palette.dominantSwatch
                    } else {
                        palette.lightMutedSwatch
                            ?: palette.lightVibrantSwatch
                            ?: palette.mutedSwatch
                            ?: palette.dominantSwatch
                    }
                    swatch?.rgb?.let { Color(it) }
                }.getOrNull()
            }
        }
        if (color != null) {
            artworkAccentCache.put(cacheKey, color)
            extractedColor = color
        }
    }

    return extractedColor
}

/**
 * 4-layer full-bleed edge-to-edge dissolving hero for Artist, Album, and Playlist detail screens.
 *
 * Layer 1: Full-bleed artwork (single cover, 2x2 mosaic, custom video/canvas, or expressive emblem)
 *          with draw-phase parallax + subtle scale driven by [lazyListState].
 * Layer 2: Multi-stop smootherstep progressive bottom blur (API 31+, zero hard seam).
 * Layer 3: Subtle top status-bar legibility veil + cached Palette artwork-tinted dissolve into
 *          [MaterialTheme.colorScheme.background].
 * Layer 4: Foreground content anchored cleanly at the bottom over the dissolved scrim.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveBleedHero(
    lazyListState: LazyListState,
    artworkUrls: List<String>,
    accentSeedUrl: String? = artworkUrls.firstOrNull(),
    modifier: Modifier = Modifier,
    enableProgressiveBlur: Boolean = true,
    emptyPlaceholderIcon: Int = R.drawable.music_note,
    backgroundContent: (@Composable BoxScope.() -> Unit)? = null,
    topOverlayContent: (@Composable BoxScope.() -> Unit)? = null,
    bottomContent: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val motionScheme = MaterialTheme.motionScheme
    val backgroundColor = MaterialTheme.colorScheme.background
    val isDarkSurface = backgroundColor.luminance() < 0.5f
    val rawAccent = rememberArtworkAccentColor(
        imageUrl = accentSeedUrl,
        isDarkSurface = isDarkSurface,
    )
    val dissolveBaseColor by animateColorAsState(
        targetValue = if (rawAccent != null) {
            lerp(backgroundColor, rawAccent, if (isDarkSurface) 0.34f else 0.24f)
        } else {
            backgroundColor
        },
        animationSpec = if (reducedMotion) snap() else motionScheme.defaultEffectsSpec(),
        label = "heroDissolveTint",
    )

    val blurMaskStops = remember {
        val steps = 16
        Array(steps + 1) { index ->
            val progress = index.toFloat() / steps.toFloat()
            val yFraction = 0.50f + progress * 0.46f
            yFraction to Color.Black.copy(alpha = smootherstep(progress))
        }
    }

    val scrimBrush = remember(dissolveBaseColor, backgroundColor) {
        Brush.verticalGradient(
            0.00f to Color.Transparent,
            0.42f to Color.Transparent,
            0.58f to dissolveBaseColor.copy(alpha = 0.22f),
            0.73f to dissolveBaseColor.copy(alpha = 0.56f),
            0.86f to lerp(dissolveBaseColor, backgroundColor, 0.62f).copy(alpha = 0.89f),
            0.95f to backgroundColor.copy(alpha = 0.98f),
            1.00f to backgroundColor,
        )
    }

    val topVeilBrush = remember(backgroundColor) {
        Brush.verticalGradient(
            0.00f to backgroundColor.copy(alpha = 0.44f),
            0.55f to backgroundColor.copy(alpha = 0.16f),
            1.00f to Color.Transparent,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isCompactLandscape = maxWidth > 540.dp
        val heroHeight = if (isCompactLandscape) {
            (maxWidth * 0.54f).coerceIn(300.dp, 390.dp)
        } else {
            (maxWidth * 1.06f).coerceIn(372.dp, 470.dp)
        }
        val contentTopFraction = if (isCompactLandscape) 0.62f else 0.68f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = heroHeight),
        ) {
            // Clipped full-bleed backdrop container prevents parallax/scale/blur from ever
            // bleeding below heroHeight behind buttons or the About card while scrolling.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .align(Alignment.TopCenter)
                    .clipToBounds(),
            ) {
                // Layer 1: Full-bleed edge-to-edge background artwork with draw-phase parallax
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (!reducedMotion && lazyListState.firstVisibleItemIndex == 0) {
                                val scrollOffset = lazyListState.firstVisibleItemScrollOffset.toFloat()
                                translationY = (scrollOffset * 0.28f).coerceAtMost(size.height * 0.45f)
                                val zoom = 1f + (scrollOffset / 1800f).coerceIn(0f, 0.08f)
                                scaleX = zoom
                                scaleY = zoom
                            }
                        },
                ) {
                    if (backgroundContent != null) {
                        backgroundContent()
                    } else {
                        BleedArtworkLayer(
                            artworkUrls = artworkUrls,
                            emptyPlaceholderIcon = emptyPlaceholderIcon,
                        )
                    }

                    // Layer 2: Smootherstep progressive bottom blur (API 31+)
                    if (enableProgressiveBlur &&
                        backgroundContent == null &&
                        artworkUrls.isNotEmpty() &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(colorStops = blurMaskStops),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                                .blur(radius = 24.dp),
                        ) {
                            BleedArtworkLayer(
                                artworkUrls = artworkUrls,
                                emptyPlaceholderIcon = emptyPlaceholderIcon,
                            )
                        }
                    }
                }

                // Layer 3A: Top status-bar & floating top-bar legibility veil
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .align(Alignment.TopCenter)
                        .background(topVeilBrush),
                )

                // Layer 3B: Artwork-tinted multi-stop bottom dissolve into background
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrimBrush),
                )
            }

            // Optional floating overlay (e.g., LocalPlaylist UCrop cover edit pill)
            if (topOverlayContent != null) {
                topOverlayContent()
            }

            // Layer 4: Foreground hero content anchored cleanly over the lower dissolve
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = (heroHeight * contentTopFraction).coerceAtLeast(210.dp))
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = bottomContent,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BleedArtworkLayer(
    artworkUrls: List<String>,
    @DrawableRes emptyPlaceholderIcon: Int,
) {
    val validUrls = remember(artworkUrls) { artworkUrls.filter { it.isNotBlank() } }
    when {
        validUrls.size >= 4 -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    AsyncImage(
                        model = validUrls[0],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    AsyncImage(
                        model = validUrls[1],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    AsyncImage(
                        model = validUrls[2],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    AsyncImage(
                        model = validUrls[3],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        validUrls.isNotEmpty() -> {
            AsyncImage(
                model = validUrls.first(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        else -> {
            val primaryContainer = MaterialTheme.colorScheme.primaryContainer
            val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
            val surfaceContainer = MaterialTheme.colorScheme.surfaceContainerHigh
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                primaryContainer.copy(alpha = 0.72f),
                                surfaceContainer,
                                tertiaryContainer.copy(alpha = 0.55f),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(emptyPlaceholderIcon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
        }
    }
}

/**
 * Smooth Material 3 Expressive collapsing top bar for media detail screens.
 * Supports floating tonal pill buttons over the hero, animated title reveal on scroll,
 * inline search mode, and multi-select mode.
 */
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun ExpressiveCollapsingTopBar(
    title: String,
    isScrolledPastHero: Boolean,
    onBackClick: () -> Unit,
    onBackLongClick: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    isSearching: Boolean = false,
    searchQuery: TextFieldValue = TextFieldValue(),
    onSearchQueryChange: ((TextFieldValue) -> Unit)? = null,
    searchFocusRequester: FocusRequester? = null,
    inSelectMode: Boolean = false,
    selectedCount: Int = 0,
    allSelected: Boolean = false,
    onExitSelectionMode: (() -> Unit)? = null,
    onToggleSelectAll: (() -> Unit)? = null,
    onSelectionMoreClick: (() -> Unit)? = null,
    selectionTitleText: String? = null,
    floatingActions: (@Composable RowScope.(isFloating: Boolean) -> Unit)? = null,
) {
    val reducedMotion = rememberReducedMotion()
    val motionScheme = MaterialTheme.motionScheme
    val isFloating = !isScrolledPastHero && !isSearching && !inSelectMode

    val containerColor by animateColorAsState(
        targetValue = if (isFloating) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = if (reducedMotion) snap() else motionScheme.defaultEffectsSpec(),
        label = "detailTopBarContainer",
    )

    val pillContainerColor by animateColorAsState(
        targetValue = if (isFloating) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
        } else {
            Color.Transparent
        },
        animationSpec = if (reducedMotion) snap() else motionScheme.fastEffectsSpec(),
        label = "detailTopBarPill",
    )

    TopAppBar(
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            scrolledContainerColor = containerColor,
        ),
        navigationIcon = {
            val navDescription = stringResource(
                if (inSelectMode || isSearching) R.string.close else R.string.cd_back,
            )
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(pillContainerColor)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        role = Role.Button,
                        onClick = {
                            when {
                                inSelectMode && onExitSelectionMode != null -> onExitSelectionMode()
                                else -> onBackClick()
                            }
                        },
                        onLongClick = if (!isSearching && !inSelectMode && onBackLongClick != null) {
                            onBackLongClick
                        } else {
                            null
                        },
                    )
                    .semantics { contentDescription = navDescription }
                    .testTag("detail_top_bar_back"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (inSelectMode) R.drawable.close else R.drawable.arrow_back,
                    ),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        title = {
            when {
                inSelectMode -> {
                    Text(
                        text = selectionTitleText
                            ?: pluralStringResource(R.plurals.n_song, selectedCount, selectedCount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                isSearching && onSearchQueryChange != null -> {
                    TextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (searchFocusRequester != null) {
                                    Modifier.focusRequester(searchFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                            .testTag("detail_search_input"),
                    )
                }

                else -> {
                    AnimatedVisibility(
                        visible = isScrolledPastHero && title.isNotBlank(),
                        enter = if (reducedMotion) {
                            fadeIn(snap())
                        } else {
                            fadeIn(motionScheme.fastEffectsSpec()) +
                                slideInVertically(motionScheme.fastSpatialSpec()) { it / 3 }
                        },
                        exit = if (reducedMotion) {
                            fadeOut(snap())
                        } else {
                            fadeOut(motionScheme.fastEffectsSpec()) +
                                slideOutVertically(motionScheme.fastSpatialSpec()) { it / 3 }
                        },
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .basicMarquee(),
                        )
                    }
                }
            }
        },
        actions = {
            when {
                inSelectMode -> {
                    if (onToggleSelectAll != null) {
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { onToggleSelectAll() },
                            modifier = Modifier.testTag("detail_select_all_checkbox"),
                        )
                    }
                    if (onSelectionMoreClick != null) {
                        FilledTonalIconButton(
                            enabled = selectedCount > 0,
                            onClick = onSelectionMoreClick,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("detail_selection_more"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = stringResource(R.string.more_options),
                            )
                        }
                    }
                }

                isSearching && onSearchQueryChange != null -> {
                    if (searchQuery.text.isNotEmpty()) {
                        FilledTonalIconButton(
                            onClick = { onSearchQueryChange(TextFieldValue()) },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("detail_clear_search"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.detail_clear_search),
                            )
                        }
                    }
                }

                floatingActions != null -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        floatingActions(isFloating)
                    }
                }
            }
        },
    )
}

/**
 * Floating-capable tonal icon button for [ExpressiveCollapsingTopBar] actions.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveTopBarActionButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    isFloating: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val motionScheme = MaterialTheme.motionScheme
    val containerColor by animateColorAsState(
        targetValue = if (isFloating) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
        } else {
            Color.Transparent
        },
        animationSpec = if (reducedMotion) snap() else motionScheme.fastEffectsSpec(),
        label = "topBarActionContainer",
    )

    FilledTonalIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier.size(48.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(21.dp),
        )
    }
}

/**
 * Unified Material 3 Expressive primary action bar for Album and all 5 Playlist screens.
 *
 * Uses an official M3E [SplitButtonLayout] (spacious intrinsic-width Play/Pause + connected
 * Shuffle trailing button) flanked inside an adaptive [FlowRow] by 52.dp morphing tonal icon
 * buttons (Save, Download with [CircularWavyProgressIndicator], More). Button labels use
 * `softWrap = false` with intrinsic widths so text never clips or truncates.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun ExpressivePlayShuffleSplitBar(
    isPlayingCurrentCollection: Boolean,
    onPlayPauseClick: () -> Unit,
    onShuffleClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSaved: Boolean? = null,
    onSaveClick: (() -> Unit)? = null,
    @DrawableRes savedIconRes: Int = R.drawable.favorite,
    @DrawableRes unsavedIconRes: Int = R.drawable.favorite_border,
    downloadState: Int? = null,
    onDownloadClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val motionScheme = MaterialTheme.motionScheme

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Leading morphing Save / Bookmark toggle
        if (isSaved != null && onSaveClick != null) {
            val saveCorner by animateDpAsState(
                targetValue = if (isSaved) 16.dp else 26.dp,
                animationSpec = nonBouncyLayoutSpec(reducedMotion),
                label = "saveMorphCorner",
            )
            val saveLabel = stringResource(if (isSaved) R.string.saved else R.string.save)
            FilledTonalIconToggleButton(
                checked = isSaved,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSaveClick()
                },
                shape = RoundedCornerShape(saveCorner),
                colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("detail_save_button"),
            ) {
                AnimatedContent(
                    targetState = isSaved,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            (fadeIn(motionScheme.fastEffectsSpec()) +
                                scaleIn(
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                    initialScale = 0.82f,
                                )) togetherWith
                                (fadeOut(motionScheme.fastEffectsSpec()) +
                                    scaleOut(
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                        targetScale = 0.82f,
                                    ))
                        }
                    },
                    label = "saveIconMorph",
                ) { saved ->
                    Icon(
                        painter = painterResource(if (saved) savedIconRes else unsavedIconRes),
                        contentDescription = saveLabel,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Primary Material 3 Expressive Play / Pause + Shuffle SplitButtonLayout
        SplitButtonLayout(
            modifier = Modifier.testTag("detail_play_shuffle_split"),
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayPauseClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("detail_play_pause_button"),
                ) {
                    AnimatedContent(
                        targetState = isPlayingCurrentCollection,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(snap()) togetherWith fadeOut(snap())
                            } else {
                                fadeIn(motionScheme.fastEffectsSpec()) togetherWith
                                    fadeOut(motionScheme.fastEffectsSpec())
                            }
                        },
                        label = "playPauseLabel",
                    ) { playing ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (playing) R.drawable.pause else R.drawable.play,
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (playing) R.string.pause else R.string.play,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            },
            trailingButton = {
                val shuffleCd = stringResource(R.string.shuffle)
                SplitButtonDefaults.TrailingButton(
                    checked = false,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onShuffleClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = shuffleCd
                        }
                        .testTag("detail_shuffle_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = null,
                        modifier = Modifier.size(SplitButtonDefaults.TrailingIconSize),
                    )
                }
            },
        )

        // Optional Download button with CircularWavyProgressIndicator
        if (downloadState != null && onDownloadClick != null) {
            val isDownloaded = downloadState == Download.STATE_COMPLETED
            val isDownloading = downloadState == Download.STATE_QUEUED ||
                downloadState == Download.STATE_DOWNLOADING
            val dlCorner by animateDpAsState(
                targetValue = if (isDownloaded) 16.dp else 26.dp,
                animationSpec = nonBouncyLayoutSpec(reducedMotion),
                label = "downloadMorphCorner",
            )
            val dlContainerColor by animateColorAsState(
                targetValue = when {
                    isDownloaded -> MaterialTheme.colorScheme.tertiaryContainer
                    isDownloading -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = if (reducedMotion) snap() else motionScheme.fastEffectsSpec(),
                label = "downloadContainerColor",
            )
            val dlContentColor by animateColorAsState(
                targetValue = when {
                    isDownloaded -> MaterialTheme.colorScheme.onTertiaryContainer
                    isDownloading -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                },
                animationSpec = if (reducedMotion) snap() else motionScheme.fastEffectsSpec(),
                label = "downloadContentColor",
            )
            val dlCd = stringResource(
                if (isDownloaded || isDownloading) R.string.remove_download else R.string.action_download,
            )

            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDownloadClick()
                },
                shape = RoundedCornerShape(dlCorner),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = dlContainerColor,
                    contentColor = dlContentColor,
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("detail_download_button"),
            ) {
                when (downloadState) {
                    Download.STATE_COMPLETED -> {
                        Icon(
                            painter = painterResource(R.drawable.offline),
                            contentDescription = dlCd,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> {
                        CircularWavyProgressIndicator(
                            color = dlContentColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    else -> {
                        Icon(
                            painter = painterResource(R.drawable.download),
                            contentDescription = dlCd,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        // Optional More Options button
        if (onMoreClick != null) {
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMoreClick()
                },
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("detail_more_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.more_vert),
                    contentDescription = stringResource(R.string.more_options),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/**
 * Adaptive zero-clip action group for ArtistScreen (Subscribe, Radio, Shuffle).
 * Every button uses intrinsic width + `softWrap = false` inside a centered [FlowRow],
 * guaranteeing zero clipped or truncated text at any width, locale, or font scale.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun ExpressiveArtistActionRow(
    isSubscribed: Boolean,
    onSubscribeClick: () -> Unit,
    onRadioClick: (() -> Unit)?,
    onShuffleClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val pillButtonShapes = ButtonDefaults.shapes(
        shape = RoundedCornerShape(26.dp),
        pressedShape = RoundedCornerShape(14.dp),
    )

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ToggleButton(
            checked = isSubscribed,
            onCheckedChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSubscribeClick()
            },
            colors = ToggleButtonDefaults.colors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            modifier = Modifier
                .heightIn(min = 50.dp)
                .testTag("artist_subscribe_button"),
        ) {
            Icon(
                painter = painterResource(
                    if (isSubscribed) R.drawable.subscribed else R.drawable.subscribe,
                ),
                contentDescription = null,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
            Text(
                text = stringResource(
                    if (isSubscribed) R.string.subscribed else R.string.subscribe,
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }

        if (onRadioClick != null) {
            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRadioClick()
                },
                shapes = pillButtonShapes,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("artist_radio_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.radio),
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.radio),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (onShuffleClick != null) {
            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShuffleClick()
                },
                shapes = pillButtonShapes,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("artist_shuffle_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.shuffle),
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shuffle),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * Normal-cased tonal metadata chip with optional M3E geometric shape badge.
 */
@Composable
fun ExpressiveMetadataChip(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    badgeShape: Shape? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(
                start = if (badgeShape != null && iconRes != null) 6.dp else 12.dp,
                end = 12.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
        ) {
            if (iconRes != null) {
                if (badgeShape != null) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(badgeShape)
                            .background(badgeContainerColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = badgeContentColor,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                } else {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Tappable tonal author / artist pill chip with optional circular avatar.
 */
@Composable
fun ExpressiveAuthorChip(
    name: String,
    modifier: Modifier = Modifier,
    avatarUrl: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(
                start = if (!avatarUrl.isNullOrBlank()) 6.dp else 14.dp,
                end = 14.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape),
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Material 3 Expressive tonal "About" card with normal-cased title and critically-damped
 * height expansion animation around [ExpandableText].
 */
@Composable
fun ExpressiveAboutCard(
    heading: String,
    text: String,
    modifier: Modifier = Modifier,
    runs: List<LinkSegment>? = null,
    collapsedMaxLines: Int = 3,
    topPadding: Dp = 4.dp,
    onEditClick: (() -> Unit)? = null,
) {
    val reducedMotion = rememberReducedMotion()
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topPadding)
            .animateContentSize(animationSpec = nonBouncyLayoutSpec(reducedMotion)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (onEditClick != null) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.edit),
                            contentDescription = stringResource(R.string.edit_playlist),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            ExpandableText(
                text = text,
                runs = runs,
                collapsedMaxLines = collapsedMaxLines,
            )
        }
    }
}
