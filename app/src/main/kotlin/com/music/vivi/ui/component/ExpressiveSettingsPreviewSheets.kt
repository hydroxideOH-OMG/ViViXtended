/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.PlayerBackgroundStyle
import com.music.vivi.constants.SliderStyle
import com.music.vivi.models.MediaMetadata
import com.music.vivi.ui.player.BlendView
import com.music.vivi.ui.player.MiniPlayerBackgroundLayer
import com.music.vivi.ui.player.backdrop.PlayerBlurBackdrop
import com.music.vivi.ui.player.backdrop.rememberArtworkBlurBitmap
import com.music.vivi.ui.theme.LocalPureBlack
import com.music.vivi.ui.theme.PlayerColorExtractor
import com.music.vivi.ui.utils.rememberReducedMotion
import com.music.vivi.utils.listItemShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

private data class LivePreviewArtworkData(
    val mediaMetadata: MediaMetadata?,
    val artworkUrl: String,
    val title: String,
    val artist: String,
    val gradientColors: List<Color>,
    val glowColors: List<Color>,
)

@Composable
private fun rememberLivePreviewArtworkData(): LivePreviewArtworkData {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val mediaMetadata by (playerConnection?.mediaMetadata?.collectAsState()
        ?: remember { mutableStateOf<MediaMetadata?>(null) })

    val fallbackArtworkUrl = remember(context.packageName) {
        "android.resource://${context.packageName}/${R.drawable.icon}"
    }
    val effectiveUrl = mediaMetadata?.thumbnailUrl?.takeIf { it.isNotBlank() } ?: fallbackArtworkUrl

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceContainerArgb = MaterialTheme.colorScheme.surfaceContainer.toArgb()

    val richFallbackGradient = remember(primary, secondary, tertiary) {
        listOf(
            colorLerp(primary, Color(0xFF2B1B4D), 0.25f),
            colorLerp(tertiary, Color(0xFF1A2238), 0.45f),
            Color(0xFF0C0E14),
        )
    }
    val richFallbackGlow = remember(primary, secondary, tertiary) {
        listOf(
            primary,
            tertiary,
            secondary,
            colorLerp(primary, Color(0xFF5B3DF5), 0.5f),
            colorLerp(tertiary, Color(0xFFE05288), 0.5f),
            Color(0xFF1F3B6D),
        )
    }

    var gradientColors by remember(richFallbackGradient) { mutableStateOf(richFallbackGradient) }
    var glowColors by remember(richFallbackGlow) { mutableStateOf(richFallbackGlow) }

    LaunchedEffect(effectiveUrl) {
        withContext(Dispatchers.IO) {
            val request = ImageRequest.Builder(context)
                .data(effectiveUrl)
                .size(120, 120)
                .allowHardware(false)
                .build()
            val bitmap = runCatching { context.imageLoader.execute(request).image?.toBitmap() }.getOrNull()
            if (bitmap != null) {
                val palette = withContext(Dispatchers.Default) {
                    Palette.from(bitmap)
                        .maximumColorCount(12)
                        .resizeBitmapArea(120 * 120)
                        .generate()
                }
                val extractedGradient = PlayerColorExtractor.extractGradientColors(
                    palette = palette,
                    fallbackColor = surfaceContainerArgb,
                )
                val extractedGlow = listOfNotNull(
                    palette.vibrantSwatch?.rgb?.let { Color(it) },
                    palette.lightVibrantSwatch?.rgb?.let { Color(it) },
                    palette.darkVibrantSwatch?.rgb?.let { Color(it) },
                    palette.mutedSwatch?.rgb?.let { Color(it) },
                    palette.lightMutedSwatch?.rgb?.let { Color(it) },
                    palette.darkMutedSwatch?.rgb?.let { Color(it) },
                ).distinct()

                withContext(Dispatchers.Main) {
                    if (extractedGradient.size >= 2) {
                        gradientColors = extractedGradient
                    }
                    if (extractedGlow.size >= 3) {
                        glowColors = extractedGlow
                    }
                }
            }
        }
    }

    return LivePreviewArtworkData(
        mediaMetadata = mediaMetadata,
        artworkUrl = effectiveUrl,
        title = mediaMetadata?.title?.takeIf { it.isNotBlank() } ?: "Now Playing",
        artist = mediaMetadata?.artists?.joinToString { it.name }?.takeIf { it.isNotBlank() } ?: "ViviMusic",
        gradientColors = gradientColors,
        glowColors = glowColors,
    )
}

/**
 * Dedicated Material 3 Expressive visual-preview modal bottom sheet for
 * Player Background Style, rendering ViviMusic's actual live backdrop composables.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerBackgroundStyleSheet(
    current: PlayerBackgroundStyle,
    values: List<PlayerBackgroundStyle>,
    onSelect: (PlayerBackgroundStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val isPureBlack = LocalPureBlack.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainerColor = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val previewData = rememberLivePreviewArtworkData()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        tonalElevation = 0.dp,
        dragHandle = { ExpressiveSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.player_background_style),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(values, key = { it.name }) { style ->
                    PlayerBackgroundRealCard(
                        style = style,
                        selected = style == current,
                        previewData = previewData,
                        onClick = { onSelect(style) },
                    )
                }
            }
        }
    }
}

/**
 * Dedicated Material 3 Expressive visual-preview modal bottom sheet for
 * Mini Player Background Style, rendering the actual [MiniPlayerBackgroundLayer] composable.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MiniPlayerBackgroundStyleSheet(
    current: PlayerBackgroundStyle,
    values: List<PlayerBackgroundStyle>,
    onSelect: (PlayerBackgroundStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val isPureBlack = LocalPureBlack.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainerColor = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val previewData = rememberLivePreviewArtworkData()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        tonalElevation = 0.dp,
        dragHandle = { ExpressiveSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.miniplayer_background_style),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(values, key = { _, style -> style.name }) { _, style ->
                    MiniPlayerBackgroundRealCard(
                        style = style,
                        selected = style == current,
                        previewData = previewData,
                        onClick = { onSelect(style) },
                    )
                }
            }
        }
    }
}

private data class SliderStyleOption(
    val style: SliderStyle,
    val squiggly: Boolean = false,
)

/**
 * Dedicated Material 3 Expressive visual-preview modal bottom sheet for
 * Player Slider Style, rendering the actual live slider composables used in the Player.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SliderStyleSheet(
    current: SliderStyle,
    squigglySlider: Boolean = false,
    thicknessScale: Float = 1f,
    onSelect: (SliderStyle, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val isPureBlack = LocalPureBlack.current
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainerColor = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val itemBaseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val options = remember {
        listOf(
            SliderStyleOption(SliderStyle.DEFAULT, false),
            SliderStyleOption(SliderStyle.WAVY, false),
            SliderStyleOption(SliderStyle.WAVY, true),
            SliderStyleOption(SliderStyle.SLIM, false),
            SliderStyleOption(SliderStyle.EXPRESSIVE, false),
            SliderStyleOption(SliderStyle.THIN, false),
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        tonalElevation = 0.dp,
        dragHandle = { ExpressiveSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.player_slider_style),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(options, key = { _, opt -> "${opt.style.name}_${opt.squiggly}" }) { index, option ->
                    val style = option.style
                    val isSelected = if (style == SliderStyle.WAVY) {
                        current == SliderStyle.WAVY && squigglySlider == option.squiggly
                    } else {
                        current == style
                    }
                    val shape = listItemShape(index, options.size)
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed && !reducedMotion) 0.985f else 1f,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "slider_style_press",
                    )
                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            itemBaseColor
                        },
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        label = "slider_style_bg",
                    )
                    val labelColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    val activeColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    val inactiveColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.24f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f)
                    }

                    Surface(
                        shape = shape,
                        color = containerColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 84.dp)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(style, option.squiggly)
                                    }
                                )
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = sliderStyleLabel(style, option.squiggly),
                                    style = if (isSelected) {
                                        MaterialTheme.typography.titleMediumEmphasized
                                    } else {
                                        MaterialTheme.typography.titleMedium
                                    },
                                    color = labelColor,
                                )
                                SelectionCheckBadge(selected = isSelected)
                            }

                            RealSliderStylePreview(
                                style = style,
                                squiggly = option.squiggly,
                                activeColor = activeColor,
                                inactiveColor = inactiveColor,
                                thicknessScale = thicknessScale,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveSheetDragHandle() {
    Box(
        modifier = Modifier
            .padding(top = 12.dp, bottom = 6.dp)
            .width(36.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f))
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectionCheckBadge(selected: Boolean) {
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "preview_check_scale",
    )
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checkScale > 0.01f) {
            Icon(
                painter = painterResource(R.drawable.check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(15.dp)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                    },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerBackgroundRealCard(
    style: PlayerBackgroundStyle,
    selected: Boolean,
    previewData: LivePreviewArtworkData,
    onClick: () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "player_bg_card_press",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "player_bg_card_border",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clipToBounds(),
                contentAlignment = Alignment.Center,
            ) {
                RealPlayerBackgroundLayer(
                    style = style,
                    previewData = previewData,
                    modifier = Modifier.fillMaxSize(),
                )

                val fgTint = if (style == PlayerBackgroundStyle.DEFAULT) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    Color.White
                }

                // Miniature player sleeve & controls overlay on top of the live backdrop
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(10.dp),
                ) {
                    if (style != PlayerBackgroundStyle.APPLE_MUSIC) {
                        AsyncImage(
                            model = previewData.artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    } else {
                        Spacer(modifier = Modifier.height(44.dp))
                    }
                    Text(
                        text = previewData.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = fgTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(fgTint.copy(alpha = 0.45f)),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = playerBackgroundStyleLabel(style),
                    style = if (selected) {
                        MaterialTheme.typography.titleSmallEmphasized
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                SelectionCheckBadge(selected = selected)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniPlayerBackgroundRealCard(
    style: PlayerBackgroundStyle,
    selected: Boolean,
    previewData: LivePreviewArtworkData,
    onClick: () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.98f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "mini_bg_card_press",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "mini_bg_card_border",
    )

    val isDynamicBg = style != PlayerBackgroundStyle.DEFAULT
    val fgColor = if (isDynamicBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isDynamicBg) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pillBaseColor = MaterialTheme.colorScheme.surfaceContainer

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Real Mini Player pill backed by the real MiniPlayerBackgroundLayer composable
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(CircleShape)
                    .clipToBounds()
                    .background(pillBaseColor),
                contentAlignment = Alignment.Center,
            ) {
                MiniPlayerBackgroundLayer(
                    style = style,
                    mediaMetadata = previewData.mediaMetadata,
                    gradientColors = if (style == PlayerBackgroundStyle.GLOW_ANIMATED) {
                        previewData.glowColors
                    } else {
                        previewData.gradientColors
                    },
                    isPlaying = !reducedMotion,
                    fallbackArtworkUrl = previewData.artworkUrl,
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AsyncImage(
                        model = previewData.artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = previewData.title,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = previewData.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = subColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isDynamicBg) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.pause),
                                contentDescription = null,
                                tint = if (isDynamicBg) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = playerBackgroundStyleLabel(style),
                    style = if (selected) {
                        MaterialTheme.typography.titleSmallEmphasized
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                SelectionCheckBadge(selected = selected)
            }
        }
    }
}

@Composable
private fun RealPlayerBackgroundLayer(
    style: PlayerBackgroundStyle,
    previewData: LivePreviewArtworkData,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val artworkUri = remember(previewData.artworkUrl) { previewData.artworkUrl.toUri() }

    Box(
        modifier = modifier.background(
            if (style == PlayerBackgroundStyle.DEFAULT) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                Color.Black
            }
        )
    ) {
        when (style) {
            PlayerBackgroundStyle.DEFAULT -> {
                // Uses theme surfaceContainer directly
            }
            PlayerBackgroundStyle.BLUR -> {
                PlayerBlurBackdrop(
                    artworkUri = artworkUri,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            PlayerBackgroundStyle.GRADIENT -> {
                val colors = previewData.gradientColors
                val stops = if (colors.size >= 3) {
                    arrayOf(0f to colors[0], 0.5f to colors[1], 1f to colors[2])
                } else if (colors.isNotEmpty()) {
                    arrayOf(0f to colors[0], 0.6f to colors[0].copy(alpha = 0.7f), 1f to Color.Black)
                } else {
                    arrayOf(0f to MaterialTheme.colorScheme.primary, 1f to Color.Black)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(colorStops = stops))
                        .background(Color.Black.copy(alpha = 0.2f)),
                )
            }
            PlayerBackgroundStyle.GLOW_ANIMATED -> {
                val colors = previewData.glowColors
                val progress = if (reducedMotion) {
                    0.25f
                } else {
                    val infiniteTransition = rememberInfiniteTransition(label = "PreviewGlow")
                    infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(20000, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "previewGlowProgress",
                    ).value
                }

                fun rotatedColorAt(index: Int): Color {
                    val size = colors.size.coerceAtLeast(1)
                    val idx = index.toFloat() + progress * size
                    val a = floor(idx).toInt() % size
                    val b = (a + 1) % size
                    val frac = idx - floor(idx)
                    return colorLerp(
                        colors.getOrElse(a) { Color.DarkGray },
                        colors.getOrElse(b) { Color.DarkGray },
                        frac,
                    )
                }

                fun oscillate(min: Float, max: Float, phase: Float): Float {
                    val v = sin(2f * PI.toFloat() * (progress + phase))
                    return min + (max - min) * ((v + 1f) * 0.5f)
                }

                val c1 = rotatedColorAt(0)
                val c2 = rotatedColorAt(1)
                val c3 = rotatedColorAt(2)
                val c4 = rotatedColorAt(3)
                val o1x = oscillate(0.0f, 1.0f, 0.00f)
                val o1y = oscillate(0.0f, 0.5f, 0.07f)
                val o2x = oscillate(1.0f, 0.0f, 0.20f)
                val o2y = oscillate(0.5f, 1.0f, 0.25f)
                val o3x = oscillate(0.2f, 0.8f, 0.33f)
                val o3y = oscillate(0.8f, 0.2f, 0.36f)
                val o4x = oscillate(0.3f, 0.7f, 0.44f)
                val o4y = oscillate(0.2f, 0.8f, 0.41f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val w = size.width
                            val h = size.height
                            val b1 = Brush.radialGradient(
                                colors = listOf(c1.copy(alpha = 0.85f), c1.copy(alpha = 0.45f), Color.Transparent),
                                center = Offset(w * o1x, h * o1y),
                                radius = w * 1.15f,
                            )
                            val b2 = Brush.radialGradient(
                                colors = listOf(c2.copy(alpha = 0.8f), c2.copy(alpha = 0.4f), Color.Transparent),
                                center = Offset(w * o2x, h * o2y),
                                radius = w * 1.05f,
                            )
                            val b3 = Brush.radialGradient(
                                colors = listOf(c3.copy(alpha = 0.75f), Color.Transparent),
                                center = Offset(w * o3x, h * o3y),
                                radius = w * 0.95f,
                            )
                            val b4 = Brush.radialGradient(
                                colors = listOf(c4.copy(alpha = 0.7f), Color.Transparent),
                                center = Offset(w * o4x, h * o4y),
                                radius = w * 1.1f,
                            )
                            onDrawBehind {
                                drawRect(Color(0xFF050505))
                                drawRect(b1)
                                drawRect(b2)
                                drawRect(b3)
                                drawRect(b4)
                            }
                        },
                )
            }
            PlayerBackgroundStyle.APPLE_MUSIC -> {
                val blurBitmap = rememberArtworkBlurBitmap(artworkUri)
                Crossfade(targetState = blurBitmap, label = "previewAppleBlur") { bmp ->
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color.Black.copy(alpha = 0.30f),
                                0.55f to Color.Black.copy(alpha = 0.46f),
                                1.00f to Color.Black.copy(alpha = 0.66f),
                            )
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.66f)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Black,
                                    0.55f to Color.Black,
                                    1.0f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                ) {
                    AsyncImage(
                        model = previewData.artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            PlayerBackgroundStyle.LIVE_MESH -> {
                AndroidView<BlendView>(
                    factory = { ctx ->
                        BlendView(ctx, isMiniPlayer = true).apply {
                            setBlurRadius(BlendView.SHALLOW_BLUR_RADIUS)
                        }
                    },
                    update = { blendView ->
                        if (!reducedMotion) {
                            blendView.startRotationAnimation()
                        } else {
                            blendView.stopRotationAnimation()
                        }
                        blendView.setImageUrl(previewData.artworkUrl)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RealSliderStylePreview(
    style: SliderStyle,
    squiggly: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    thicknessScale: Float,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    var previewValue by remember(style, squiggly) { mutableFloatStateOf(0.58f) }
    val sliderColors = SliderDefaults.colors(
        thumbColor = activeColor,
        activeTrackColor = activeColor,
        inactiveTrackColor = inactiveColor,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
    )

    Box(
        modifier = modifier.height(38.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (style) {
            SliderStyle.DEFAULT -> {
                Slider(
                    value = previewValue,
                    onValueChange = { previewValue = it },
                    valueRange = 0f..1f,
                    colors = sliderColors,
                    track = { sliderState ->
                        ScaledDefaultSliderTrack(
                            sliderState = sliderState,
                            colors = sliderColors,
                            enabled = true,
                            thicknessScale = thicknessScale,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SliderStyle.WAVY -> {
                if (squiggly) {
                    SquigglySlider(
                        value = previewValue,
                        onValueChange = { previewValue = it },
                        valueRange = 0f..1f,
                        colors = sliderColors,
                        isPlaying = !reducedMotion,
                        strokeWidth = scaledWavySliderStrokeWidth(5.dp, thicknessScale),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    WavySlider(
                        value = previewValue,
                        onValueChange = { previewValue = it },
                        valueRange = 0f..1f,
                        colors = sliderColors,
                        isPlaying = !reducedMotion,
                        strokeWidth = scaledWavySliderStrokeWidth(4.dp, thicknessScale),
                        thumbRadius = scaledWavySliderThumbRadius(thicknessScale),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            SliderStyle.SLIM -> {
                Slider(
                    value = previewValue,
                    onValueChange = { previewValue = it },
                    valueRange = 0f..1f,
                    thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                    track = { sliderState ->
                        PlayerSliderTrack(
                            sliderState = sliderState,
                            trackHeight = scaledSlimSliderHeight(isActive = false, scale = thicknessScale),
                            colors = sliderColors,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SliderStyle.EXPRESSIVE -> {
                ExpressiveWavySlider(
                    value = { previewValue },
                    onValueChange = { previewValue = it },
                    valueRange = 0f..1f,
                    isPlaying = !reducedMotion,
                    activeTrackColor = activeColor,
                    inactiveTrackColor = inactiveColor,
                    thumbColor = activeColor,
                    strokeWidth = scaledWavySliderStrokeWidth(5.dp, thicknessScale),
                    thumbRadius = scaledWavySliderThumbRadius(thicknessScale),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SliderStyle.THIN -> {
                ThinSlider(
                    value = previewValue,
                    onValueChange = { previewValue = it },
                    valueRange = 0f..1f,
                    colors = sliderColors,
                    idleHeight = scaledThinSliderHeight(isActive = false, scale = thicknessScale),
                    activeHeight = scaledThinSliderHeight(isActive = true, scale = thicknessScale),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun playerBackgroundStyleLabel(style: PlayerBackgroundStyle): String = when (style) {
    PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
    PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
    PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
    PlayerBackgroundStyle.GLOW_ANIMATED -> stringResource(R.string.glow_animated)
    PlayerBackgroundStyle.APPLE_MUSIC -> stringResource(R.string.apple_music)
    PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
}

@Composable
fun sliderStyleLabel(style: SliderStyle, squigglySlider: Boolean = false): String = when (style) {
    SliderStyle.DEFAULT -> stringResource(R.string.default_)
    SliderStyle.WAVY -> if (squigglySlider) stringResource(R.string.squiggly) else stringResource(R.string.wavy)
    SliderStyle.SLIM -> stringResource(R.string.slim)
    SliderStyle.EXPRESSIVE -> stringResource(R.string.expressive_wavy)
    SliderStyle.THIN -> stringResource(R.string.thin_slider)
}
