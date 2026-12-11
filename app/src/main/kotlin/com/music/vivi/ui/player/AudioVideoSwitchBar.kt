/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.player

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.music.vivi.R
import com.music.vivi.ui.utils.rememberReducedMotion
import com.music.vivi.utils.MediaFormatMode

/**
 * Material 3 Expressive Standard Button Group with Expanding Active Pill
 * for switching between Song and Video in the M3E player.
 *
 * - Active pill expands with M3E spring physics to show icon + label.
 * - Inactive side contracts into a compact circular/squircle icon pill.
 * - Long-pressing either button forces the manual match picker to override cached pairings.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun AudioVideoSwitchBar(
    currentMode: MediaFormatMode,
    loadingMode: MediaFormatMode?,
    enabled: Boolean,
    activeContainerColor: Color,
    activeContentColor: Color,
    inactiveContainerColor: Color,
    inactiveContentColor: Color,
    onSelectMode: (MediaFormatMode) -> Unit,
    onLongPressMode: (MediaFormatMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.testTag("audio_video_switch_bar"),
    ) {
        ExpandingModePill(
            isSelected = currentMode == MediaFormatMode.SONG,
            isLoading = loadingMode == MediaFormatMode.SONG,
            enabled = enabled,
            isLeading = true,
            iconRes = R.drawable.music_note,
            label = stringResource(R.string.media_format_song),
            activeContainerColor = activeContainerColor,
            activeContentColor = activeContentColor,
            inactiveContainerColor = inactiveContainerColor,
            inactiveContentColor = inactiveContentColor,
            onClick = { onSelectMode(MediaFormatMode.SONG) },
            onLongClick = { onLongPressMode(MediaFormatMode.SONG) },
            tag = "audio_video_song_button",
        )

        ExpandingModePill(
            isSelected = currentMode == MediaFormatMode.VIDEO,
            isLoading = loadingMode == MediaFormatMode.VIDEO,
            enabled = enabled,
            isLeading = false,
            iconRes = R.drawable.ic_music_video,
            label = stringResource(R.string.media_format_video),
            activeContainerColor = activeContainerColor,
            activeContentColor = activeContentColor,
            inactiveContainerColor = inactiveContainerColor,
            inactiveContentColor = inactiveContentColor,
            onClick = { onSelectMode(MediaFormatMode.VIDEO) },
            onLongClick = { onLongPressMode(MediaFormatMode.VIDEO) },
            tag = "audio_video_video_button",
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ExpandingModePill(
    isSelected: Boolean,
    isLoading: Boolean,
    enabled: Boolean,
    isLeading: Boolean,
    @DrawableRes iconRes: Int,
    label: String,
    activeContainerColor: Color,
    activeContentColor: Color,
    inactiveContainerColor: Color,
    inactiveContentColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    tag: String,
) {
    val motionScheme = MaterialTheme.motionScheme
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed) 0.94f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "avPillScale",
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) activeContainerColor else inactiveContainerColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "avPillContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) activeContentColor else inactiveContentColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "avPillContentColor",
    )

    // M3E Standard Button Group shape morph:
    // Active pill takes a full rounded pill (20.dp); inactive button uses a tighter inner corner (10.dp).
    val innerCorner by animateDpAsState(
        targetValue = if (isSelected) 20.dp else 10.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "avPillInnerCorner",
    )
    val pillShape = if (isLeading) {
        RoundedCornerShape(
            topStart = 20.dp,
            bottomStart = 20.dp,
            topEnd = innerCorner,
            bottomEnd = innerCorner,
        )
    } else {
        RoundedCornerShape(
            topStart = innerCorner,
            bottomStart = innerCorner,
            topEnd = 20.dp,
            bottomEnd = 20.dp,
        )
    }

    val horizontalPadding by animateDpAsState(
        targetValue = if (isSelected) 16.dp else 12.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "avPillPadding",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .testTag(tag)
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .height(40.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(pillShape)
            .background(containerColor)
            .semantics { selected = isSelected }
            .combinedClickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true, color = contentColor),
                role = Role.Tab,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = horizontalPadding),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (isLoading) {
                if (reducedMotion) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(contentColor.copy(alpha = 0.85f)),
                    )
                } else {
                    LoadingIndicator(
                        color = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
            }

            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(motionScheme.fastEffectsSpec()) +
                    expandHorizontally(
                        animationSpec = motionScheme.fastSpatialSpec(),
                        expandFrom = Alignment.Start,
                    ),
                exit = fadeOut(motionScheme.fastEffectsSpec()) +
                    shrinkHorizontally(
                        animationSpec = motionScheme.fastSpatialSpec(),
                        shrinkTowards = Alignment.Start,
                    ),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = contentColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
