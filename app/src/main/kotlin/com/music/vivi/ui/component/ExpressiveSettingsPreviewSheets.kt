/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.vivi.R
import com.music.vivi.constants.PlayerBackgroundStyle
import com.music.vivi.constants.PureBlackKey
import com.music.vivi.constants.SliderStyle
import com.music.vivi.ui.utils.rememberReducedMotion
import com.music.vivi.utils.listItemShape
import com.music.vivi.utils.rememberPreference
import kotlin.math.PI
import kotlin.math.sin

/**
 * Dedicated Material 3 Expressive visual-preview modal bottom sheet for
 * Player Background Style (one of the 3 approved visual-preview pickers).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerBackgroundStyleSheet(
    current: PlayerBackgroundStyle,
    values: List<PlayerBackgroundStyle>,
    onSelect: (PlayerBackgroundStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainerColor = if (pureBlack) Color(0xFF0E0E0E) else MaterialTheme.colorScheme.surfaceContainerLow

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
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
                items(values) { style ->
                    BackgroundStyleVisualCard(
                        style = style,
                        selected = style == current,
                        isMiniPlayer = false,
                        onClick = { onSelect(style) },
                    )
                }
            }
        }
    }
}

/**
 * Dedicated Material 3 Expressive visual-preview modal bottom sheet for
 * Mini Player Background Style (one of the 3 approved visual-preview pickers).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MiniPlayerBackgroundStyleSheet(
    current: PlayerBackgroundStyle,
    values: List<PlayerBackgroundStyle>,
    onSelect: (PlayerBackgroundStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainerColor = if (pureBlack) Color(0xFF0E0E0E) else MaterialTheme.colorScheme.surfaceContainerLow

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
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
                itemsIndexed(values) { _, style ->
                    BackgroundStyleVisualCard(
                        style = style,
                        selected = style == current,
                        isMiniPlayer = true,
                        onClick = { onSelect(style) },
                    )
                }
            }
        }
    }
}

/**
 * Dedicated Material 3 Expressive visual-preview modal bottom sheet for
 * Slider Style (one of the 3 approved visual-preview pickers).
 */
private data class SliderStyleOption(
    val style: SliderStyle,
    val squiggly: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SliderStyleSheet(
    current: SliderStyle,
    squigglySlider: Boolean = false,
    thicknessScale: Float = 1f,
    onSelect: (SliderStyle, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainerColor = if (pureBlack) Color(0xFF0E0E0E) else MaterialTheme.colorScheme.surfaceContainerLow
    val itemBaseColor = if (pureBlack) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHigh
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
                itemsIndexed(options) { index, option ->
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
                        targetValue = if (isPressed && !reducedMotion) 0.98f else 1f,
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
                    val activeTrackColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    }
                    val inactiveTrackColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.22f)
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
                                .defaultMinSize(minHeight = 76.dp)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(style, option.squiggly)
                                    }
                                )
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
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

                            SliderStylePreviewTrack(
                                style = style,
                                squiggly = option.squiggly,
                                activeColor = activeTrackColor,
                                inactiveColor = inactiveTrackColor,
                                thicknessScale = thicknessScale.coerceIn(0.6f, 1.8f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp),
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
private fun BackgroundStyleVisualCard(
    style: PlayerBackgroundStyle,
    selected: Boolean,
    isMiniPlayer: Boolean,
    onClick: () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "bg_card_press",
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHighest

    val borderColor by animateColorAsState(
        targetValue = if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "bg_card_border",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerHigh,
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
            // Live backdrop preview canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isMiniPlayer) 58.dp else 94.dp)
                    .clip(if (isMiniPlayer) CircleShape else RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (style) {
                        PlayerBackgroundStyle.DEFAULT -> {
                            drawRect(color = surfaceHigh)
                        }
                        PlayerBackgroundStyle.GRADIENT -> {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.85f),
                                        secondary.copy(alpha = 0.65f),
                                        Color(0xFF141418),
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height),
                                )
                            )
                        }
                        PlayerBackgroundStyle.BLUR -> {
                            drawRect(color = Color(0xFF1A1B22))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primary.copy(alpha = 0.68f), Color.Transparent),
                                    center = Offset(size.width * 0.28f, size.height * 0.35f),
                                    radius = size.width * 0.65f,
                                ),
                                radius = size.width * 0.65f,
                                center = Offset(size.width * 0.28f, size.height * 0.35f),
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(tertiary.copy(alpha = 0.58f), Color.Transparent),
                                    center = Offset(size.width * 0.78f, size.height * 0.68f),
                                    radius = size.width * 0.58f,
                                ),
                                radius = size.width * 0.58f,
                                center = Offset(size.width * 0.78f, size.height * 0.68f),
                            )
                        }
                        PlayerBackgroundStyle.GLOW_ANIMATED -> {
                            drawRect(color = Color(0xFF0E1018))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primary.copy(alpha = 0.92f), primary.copy(alpha = 0.25f), Color.Transparent),
                                    center = Offset(size.width * 0.2f, size.height * 0.25f),
                                    radius = size.width * 0.6f,
                                ),
                                radius = size.width * 0.6f,
                                center = Offset(size.width * 0.2f, size.height * 0.25f),
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(tertiary.copy(alpha = 0.85f), Color.Transparent),
                                    center = Offset(size.width * 0.82f, size.height * 0.75f),
                                    radius = size.width * 0.55f,
                                ),
                                radius = size.width * 0.55f,
                                center = Offset(size.width * 0.82f, size.height * 0.75f),
                            )
                        }
                        PlayerBackgroundStyle.APPLE_MUSIC -> {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF421C4E),
                                        Color(0xFF1F2B52),
                                        Color(0xFF10131C),
                                    )
                                )
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFE06D94).copy(alpha = 0.55f), Color.Transparent),
                                    center = Offset(size.width * 0.65f, size.height * 0.3f),
                                    radius = size.width * 0.5f,
                                ),
                                radius = size.width * 0.5f,
                                center = Offset(size.width * 0.65f, size.height * 0.3f),
                            )
                        }
                        PlayerBackgroundStyle.LIVE_MESH -> {
                            drawRect(color = Color(0xFF11131E))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primary.copy(alpha = 0.8f), Color.Transparent),
                                    center = Offset(size.width * 0.18f, size.height * 0.75f),
                                    radius = size.width * 0.55f,
                                ),
                                radius = size.width * 0.55f,
                                center = Offset(size.width * 0.18f, size.height * 0.75f),
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(secondary.copy(alpha = 0.75f), Color.Transparent),
                                    center = Offset(size.width * 0.55f, size.height * 0.2f),
                                    radius = size.width * 0.5f,
                                ),
                                radius = size.width * 0.5f,
                                center = Offset(size.width * 0.55f, size.height * 0.2f),
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(tertiary.copy(alpha = 0.8f), Color.Transparent),
                                    center = Offset(size.width * 0.88f, size.height * 0.55f),
                                    radius = size.width * 0.5f,
                                ),
                                radius = size.width * 0.5f,
                                center = Offset(size.width * 0.88f, size.height * 0.55f),
                            )
                        }
                    }
                }

                // Miniature player or mini-player silhouette overlay
                val fgTint = if (style == PlayerBackgroundStyle.DEFAULT) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    Color.White
                }
                if (isMiniPlayer) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(fgTint.copy(alpha = 0.26f))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(fgTint.copy(alpha = 0.85f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.35f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(fgTint.copy(alpha = 0.48f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(fgTint.copy(alpha = 0.28f))
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(fgTint.copy(alpha = 0.30f))
                        )
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(fgTint.copy(alpha = 0.82f))
                        )
                        Box(
                            modifier = Modifier
                                .width(78.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(fgTint.copy(alpha = 0.38f))
                        )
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
private fun SliderStylePreviewTrack(
    style: SliderStyle,
    squiggly: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    thicknessScale: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val centerY = size.height / 2f
        val progress = 0.58f
        val activeEndX = size.width * progress

        when (style) {
            SliderStyle.DEFAULT -> {
                val trackH = 5.dp.toPx() * thicknessScale
                drawLine(
                    color = inactiveColor,
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = activeColor,
                    start = Offset(0f, centerY),
                    end = Offset(activeEndX, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = activeColor,
                    radius = 7.dp.toPx(),
                    center = Offset(activeEndX, centerY),
                )
            }
            SliderStyle.WAVY -> {
                val strokeW = (if (squiggly) 4.5.dp else 4.dp).toPx() * thicknessScale
                val amplitude = (if (squiggly) 5.5.dp else 3.8.dp).toPx()
                val wavelength = (if (squiggly) 15.dp else 24.dp).toPx()
                val wavePath = Path().apply {
                    moveTo(0f, centerY)
                    var x = 0f
                    while (x <= activeEndX) {
                        val y = centerY + amplitude * sin((x / wavelength) * 2f * PI.toFloat())
                        lineTo(x, y)
                        x += 3f
                    }
                }
                drawLine(
                    color = inactiveColor,
                    start = Offset(activeEndX + 8.dp.toPx(), centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )
                drawPath(
                    path = wavePath,
                    color = activeColor,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                if (squiggly) {
                    drawCircle(
                        color = activeColor,
                        radius = 6.5.dp.toPx(),
                        center = Offset(activeEndX, centerY),
                    )
                } else {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(activeEndX - 2.dp.toPx(), centerY - 9.dp.toPx()),
                        size = Size(4.dp.toPx(), 18.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }
            }
            SliderStyle.SLIM -> {
                val trackH = 4.dp.toPx() * thicknessScale
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(0f, centerY - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(trackH, trackH),
                )
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, centerY - trackH / 2f),
                    size = Size(activeEndX, trackH),
                    cornerRadius = CornerRadius(trackH, trackH),
                )
            }
            SliderStyle.EXPRESSIVE -> {
                val trackH = 8.dp.toPx() * thicknessScale
                val gap = 7.dp.toPx()
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, centerY - trackH / 2f),
                    size = Size((activeEndX - gap).coerceAtLeast(0f), trackH),
                    cornerRadius = CornerRadius(trackH, trackH),
                )
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(activeEndX + gap, centerY - trackH / 2f),
                    size = Size((size.width - activeEndX - gap).coerceAtLeast(0f), trackH),
                    cornerRadius = CornerRadius(trackH, trackH),
                )
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(activeEndX - 2.2.dp.toPx(), centerY - 11.dp.toPx()),
                    size = Size(4.4.dp.toPx(), 22.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }
            SliderStyle.THIN -> {
                val trackH = 2.5.dp.toPx() * thicknessScale
                drawLine(
                    color = inactiveColor,
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = activeColor,
                    start = Offset(0f, centerY),
                    end = Offset(activeEndX, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = activeColor,
                    radius = 5.dp.toPx(),
                    center = Offset(activeEndX, centerY),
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
