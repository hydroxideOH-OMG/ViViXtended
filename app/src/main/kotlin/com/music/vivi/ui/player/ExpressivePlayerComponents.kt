/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.player

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.exoplayer.offline.Download
import com.music.vivi.LocalListenTogetherManager
import com.music.vivi.R
import com.music.vivi.constants.PlayerHorizontalPadding
import com.music.vivi.listentogether.RoomRole
import com.music.vivi.ui.component.CastButton
import kotlin.math.exp

/**
 * Smooth frame-driven continuous rotation for the clover artwork.
 * Accelerates smoothly on play and coasts softly to a stop at its current angle on pause,
 * exiting completely when idle so zero frames are scheduled while paused.
 */
@Composable
fun rememberSmoothCloverRotation(isActive: Boolean): State<Float> {
    val angle = remember { mutableFloatStateOf(0f) }
    val speed = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isActive) {
        val targetSpeed = if (isActive) 18f else 0f // 360 deg / 20s
        if (!isActive && speed.floatValue <= 0.05f) {
            speed.floatValue = 0f
            return@LaunchedEffect
        }
        var lastFrameNanos = 0L
        while (isActive || speed.floatValue > 0.05f) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val blend = 1f - exp(-5.5f * dt)
                    speed.floatValue += (targetSpeed - speed.floatValue) * blend
                    angle.floatValue = (angle.floatValue + speed.floatValue * dt) % 360f
                }
                lastFrameNanos = frameNanos
            }
        }
        if (!isActive) {
            speed.floatValue = 0f
        }
    }
    return angle
}

/**
 * Material 3 Expressive 3-slot player top header:
 * Left: tactile minimise pill
 * Center: tonal "Playing from" source chip with smooth spring resize & glide
 * Right: Cast button aligned cleanly at the trailing edge
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressivePlayerHeader(
    queueTitle: String?,
    albumTitle: String?,
    textColor: Color,
    pillContainerColor: Color,
    onCollapse: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState = listenTogetherManager?.role?.collectAsState(initial = RoomRole.NONE)
    val listenTogetherRole = listenTogetherRoleState?.value ?: RoomRole.NONE

    val minimizeInteraction = remember { MutableInteractionSource() }
    val isMinimizePressed by minimizeInteraction.collectIsPressedAsState()
    val minimizeScale = animateFloatAsState(
        targetValue = if (isMinimizePressed) 0.90f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "minimizePillScale",
    )

    val pillHeight = if (compact) 34.dp else 36.dp
    val sideSlotWidth = 48.dp

    val playingFromText = when {
        listenTogetherRole == RoomRole.HOST -> "Hosting Listen Together"
        listenTogetherRole == RoomRole.GUEST -> "Listening Together"
        !albumTitle.isNullOrBlank() -> albumTitle
        !queueTitle.isNullOrBlank() -> queueTitle
        else -> stringResource(R.string.now_playing)
    }

    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
    val effectsIn = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val effectsOut = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val fastSpatialOffset = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compact) 16.dp else 20.dp,
                vertical = if (compact) 4.dp else 8.dp,
            ),
    ) {
        // Left slot: tactile minimise pill
        Box(
            modifier = Modifier.width(sideSlotWidth),
            contentAlignment = Alignment.CenterStart,
        ) {
            Surface(
                onClick = onCollapse,
                interactionSource = minimizeInteraction,
                shape = CircleShape,
                color = pillContainerColor,
                contentColor = textColor,
                modifier = Modifier
                    .defaultMinSize(minWidth = 46.dp, minHeight = pillHeight)
                    .height(pillHeight)
                    .graphicsLayer {
                        scaleX = minimizeScale.value
                        scaleY = minimizeScale.value
                    }
                    .testTag("expressive_player_minimize_pill"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.expand_more),
                        contentDescription = stringResource(R.string.player_minimize),
                        tint = textColor,
                        modifier = Modifier.size(if (compact) 20.dp else 22.dp),
                    )
                }
            }
        }

        // Center slot: Playing-from tonal chip
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = pillContainerColor,
                contentColor = textColor,
                modifier = Modifier
                    .heightIn(min = pillHeight)
                    .testTag("expressive_player_source_chip"),
            ) {
                AnimatedContent(
                    targetState = playingFromText,
                    transitionSpec = {
                        (fadeIn(effectsIn) + slideInVertically(spatialSpec) { it / 3 })
                            .togetherWith(fadeOut(effectsOut) + slideOutVertically(fastSpatialOffset) { -it / 3 })
                            .using(SizeTransform(clip = true, sizeAnimationSpec = { _, _ -> sizeSpec }))
                    },
                    contentAlignment = Alignment.Center,
                    label = "expressivePlayingFromChip",
                ) { labelText ->
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 7.dp)
                            .basicMarquee(iterations = 1, initialDelayMillis = 2400, velocity = 30.dp),
                    )
                }
            }
        }

        // Right slot: Cast button aligned cleanly at top right
        Box(
            modifier = Modifier
                .width(sideSlotWidth)
                .height(40.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            CastButton(
                modifier = Modifier.size(40.dp),
                tintColor = textColor,
                showBackground = false,
            )
        }
    }
}

/**
 * Connected morphing Download/Like (or Fullscreen/Lyrics Options) action pills
 * with interruptible MotionScheme corner morphing, smooth color glide, and draw-phase press scale.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMorphingActionPair(
    showInlineLyrics: Boolean,
    isFullScreen: Boolean,
    downloadState: Int?,
    isLiked: Boolean,
    activeContainerColor: Color,
    activeContentColor: Color,
    inactiveContainerColor: Color,
    inactiveContentColor: Color,
    onToggleFullscreen: () -> Unit,
    onToggleDownload: () -> Unit,
    onOpenLyricsMenu: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillSize = 44.dp
    val outerCorner = pillSize / 2
    val isLeadingActive = if (showInlineLyrics) isFullScreen else downloadState == Download.STATE_COMPLETED
    val isTrailingActive = if (showInlineLyrics) false else isLiked

    val leadingInnerCorner by animateDpAsState(
        targetValue = if (isLeadingActive) outerCorner else 6.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionLeadingCorner",
    )
    val trailingInnerCorner by animateDpAsState(
        targetValue = if (isTrailingActive) outerCorner else 6.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionTrailingCorner",
    )

    val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val leadingBg by animateColorAsState(
        targetValue = if (isLeadingActive) activeContainerColor else inactiveContainerColor,
        animationSpec = colorSpec,
        label = "actionLeadingBg",
    )
    val leadingFg by animateColorAsState(
        targetValue = if (isLeadingActive) activeContentColor else inactiveContentColor,
        animationSpec = colorSpec,
        label = "actionLeadingFg",
    )
    val trailingBg by animateColorAsState(
        targetValue = if (isTrailingActive) activeContainerColor else inactiveContainerColor,
        animationSpec = colorSpec,
        label = "actionTrailingBg",
    )
    val trailingFg by animateColorAsState(
        targetValue = if (isTrailingActive) activeContentColor else inactiveContentColor,
        animationSpec = colorSpec,
        label = "actionTrailingFg",
    )

    val leadingInteraction = remember { MutableInteractionSource() }
    val trailingInteraction = remember { MutableInteractionSource() }
    val isLeadingPressed by leadingInteraction.collectIsPressedAsState()
    val isTrailingPressed by trailingInteraction.collectIsPressedAsState()

    val leadingScale = animateFloatAsState(
        targetValue = if (isLeadingPressed) 0.90f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionLeadingScale",
    )
    val trailingScale = animateFloatAsState(
        targetValue = if (isTrailingPressed) 0.90f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionTrailingScale",
    )

    val effectsIn = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val effectsOut = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val scaleSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Surface(
            onClick = { if (showInlineLyrics) onToggleFullscreen() else onToggleDownload() },
            interactionSource = leadingInteraction,
            shape = RoundedCornerShape(
                topStart = outerCorner,
                bottomStart = outerCorner,
                topEnd = leadingInnerCorner,
                bottomEnd = leadingInnerCorner,
            ),
            color = leadingBg,
            contentColor = leadingFg,
            modifier = Modifier
                .size(pillSize)
                .graphicsLayer {
                    scaleX = leadingScale.value
                    scaleY = leadingScale.value
                }
                .testTag("expressive_action_leading"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = showInlineLyrics to downloadState,
                    transitionSpec = {
                        (fadeIn(effectsIn) + scaleIn(animationSpec = scaleSpring, initialScale = 0.78f))
                            .togetherWith(fadeOut(effectsOut) + scaleOut(animationSpec = effectsOut, targetScale = 0.78f))
                    },
                    contentAlignment = Alignment.Center,
                    label = "expressiveLeadingActionIcon",
                ) { (lyricsMode, dlState) ->
                    if (lyricsMode) {
                        Icon(
                            painter = painterResource(R.drawable.fullscreen),
                            contentDescription = stringResource(R.string.player_fullscreen_lyrics),
                            tint = leadingFg,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        when (dlState) {
                            Download.STATE_COMPLETED -> {
                                Icon(
                                    painter = painterResource(R.drawable.offline),
                                    contentDescription = stringResource(R.string.player_downloaded),
                                    tint = leadingFg,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> {
                                CircularWavyProgressIndicator(
                                    color = leadingFg,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            else -> {
                                Icon(
                                    painter = painterResource(R.drawable.download),
                                    contentDescription = stringResource(R.string.player_download),
                                    tint = leadingFg,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            onClick = { if (showInlineLyrics) onOpenLyricsMenu() else onToggleLike() },
            interactionSource = trailingInteraction,
            shape = RoundedCornerShape(
                topStart = trailingInnerCorner,
                bottomStart = trailingInnerCorner,
                topEnd = outerCorner,
                bottomEnd = outerCorner,
            ),
            color = trailingBg,
            contentColor = trailingFg,
            modifier = Modifier
                .size(pillSize)
                .graphicsLayer {
                    scaleX = trailingScale.value
                    scaleY = trailingScale.value
                }
                .testTag("expressive_action_trailing"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = showInlineLyrics to isLiked,
                    transitionSpec = {
                        (fadeIn(effectsIn) + scaleIn(animationSpec = scaleSpring, initialScale = 0.75f))
                            .togetherWith(fadeOut(effectsOut) + scaleOut(animationSpec = effectsOut, targetScale = 0.75f))
                    },
                    contentAlignment = Alignment.Center,
                    label = "expressiveTrailingActionIcon",
                ) { (lyricsMode, liked) ->
                    if (lyricsMode) {
                        Icon(
                            painter = painterResource(R.drawable.more_horiz),
                            contentDescription = stringResource(R.string.player_lyrics_options),
                            tint = trailingFg,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Icon(
                            painter = painterResource(
                                if (liked) R.drawable.favorite else R.drawable.favorite_border
                            ),
                            contentDescription = stringResource(
                                if (liked) R.string.player_unlike else R.string.player_like
                            ),
                            tint = trailingFg,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Expressive playback transport controls:
 * - Previous & Next are fixed-size true circles (CircleShape) with spring press scale + micro-nudge
 * - Play/Pause keeps its icon + text label with smooth interruptible corner morphing & spring physics
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressivePlaybackControls(
    effectiveIsPlaying: Boolean,
    playbackState: Int,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    isListenTogetherGuest: Boolean,
    isMuted: Boolean,
    sideContainerColor: Color,
    sideContentColor: Color,
    playContainerColor: Color,
    playContentColor: Color,
    isLandscape: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val controlSize = if (isLandscape) 56.dp else 64.dp
    val iconSize = if (isLandscape) 26.dp else 30.dp
    val buttonGap = if (isLandscape) 10.dp else 12.dp

    val prevInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    val isPrevPressed by prevInteraction.collectIsPressedAsState()
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val isNextPressed by nextInteraction.collectIsPressedAsState()

    val prevScale = animateFloatAsState(
        targetValue = if (isPrevPressed) 0.91f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "prevScale",
    )
    val playScale = animateFloatAsState(
        targetValue = if (isPlayPressed) 0.95f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "playScale",
    )
    val nextScale = animateFloatAsState(
        targetValue = if (isNextPressed) 0.91f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "nextScale",
    )

    val nudgePx = with(LocalDensity.current) { 2.dp.toPx() }
    val prevNudge = animateFloatAsState(
        targetValue = if (isPrevPressed) -nudgePx else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "prevNudge",
    )
    val nextNudge = animateFloatAsState(
        targetValue = if (isNextPressed) nudgePx else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "nextNudge",
    )

    val playCornerRadius by animateDpAsState(
        targetValue = if (effectiveIsPlaying) {
            if (isLandscape) 18.dp else 20.dp
        } else {
            controlSize / 2
        },
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "expressivePlayCorner",
    )

    val prevEnabled = canSkipPrevious && !isListenTogetherGuest
    val nextEnabled = canSkipNext && !isListenTogetherGuest
    val prevAlpha = animateFloatAsState(
        targetValue = if (prevEnabled) 1f else 0.42f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "prevAlpha",
    )
    val nextAlpha = animateFloatAsState(
        targetValue = if (nextEnabled) 1f else 0.42f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "nextAlpha",
    )

    val effectsIn = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val effectsOut = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val scaleSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()

    val playIconRes = when {
        isListenTogetherGuest -> if (isMuted) R.drawable.volume_off else R.drawable.volume_up
        playbackState == Player.STATE_ENDED -> R.drawable.replay
        effectiveIsPlaying -> R.drawable.pause
        else -> R.drawable.play
    }
    val playPauseText = when {
        isListenTogetherGuest -> if (isMuted) stringResource(R.string.unmute) else stringResource(R.string.mute)
        effectiveIsPlaying -> stringResource(R.string.pause)
        else -> stringResource(R.string.play)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(buttonGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PlayerHorizontalPadding),
    ) {
        // Previous: guaranteed true circle
        Surface(
            onClick = onPrevious,
            enabled = prevEnabled,
            shape = CircleShape,
            color = sideContainerColor,
            contentColor = sideContentColor,
            interactionSource = prevInteraction,
            modifier = Modifier
                .size(controlSize)
                .graphicsLayer {
                    scaleX = prevScale.value
                    scaleY = prevScale.value
                    alpha = prevAlpha.value
                }
                .testTag("expressive_skip_previous"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.skip_previous),
                    contentDescription = stringResource(R.string.player_skip_previous),
                    tint = sideContentColor,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer { translationX = prevNudge.value },
                )
            }
        }

        // Play / Pause: flexible labeled morphing pill
        Surface(
            onClick = onPlayPause,
            shape = RoundedCornerShape(playCornerRadius),
            color = playContainerColor,
            contentColor = playContentColor,
            interactionSource = playInteraction,
            modifier = Modifier
                .weight(1f)
                .height(controlSize)
                .graphicsLayer {
                    scaleX = playScale.value
                    scaleY = playScale.value
                }
                .testTag("expressive_play_pause"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                AnimatedContent(
                    targetState = playIconRes,
                    transitionSpec = {
                        (fadeIn(effectsIn) + scaleIn(animationSpec = scaleSpring, initialScale = 0.80f))
                            .togetherWith(fadeOut(effectsOut) + scaleOut(animationSpec = effectsOut, targetScale = 0.80f))
                    },
                    contentAlignment = Alignment.Center,
                    label = "expressivePlayIcon",
                ) { iconRes ->
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = playPauseText,
                        tint = playContentColor,
                        modifier = Modifier.size(iconSize),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                AnimatedContent(
                    targetState = playPauseText,
                    transitionSpec = {
                        (fadeIn(effectsIn) + scaleIn(animationSpec = scaleSpring, initialScale = 0.88f))
                            .togetherWith(fadeOut(effectsOut) + scaleOut(animationSpec = effectsOut, targetScale = 0.88f))
                            .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ -> sizeSpec }))
                    },
                    contentAlignment = Alignment.Center,
                    label = "expressivePlayLabel",
                ) { labelText ->
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = playContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Next: guaranteed true circle
        Surface(
            onClick = onNext,
            enabled = nextEnabled,
            shape = CircleShape,
            color = sideContainerColor,
            contentColor = sideContentColor,
            interactionSource = nextInteraction,
            modifier = Modifier
                .size(controlSize)
                .graphicsLayer {
                    scaleX = nextScale.value
                    scaleY = nextScale.value
                    alpha = nextAlpha.value
                }
                .testTag("expressive_skip_next"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.skip_next),
                    contentDescription = stringResource(R.string.player_skip_next),
                    tint = sideContentColor,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer { translationX = nextNudge.value },
                )
            }
        }
    }
}

private enum class ExpressiveToolbarPosition { LEADING, MIDDLE, TRAILING }

/**
 * Docked (non-floating) Material 3 Expressive bottom toolbar for Expressive player:
 * - Left: compact connected morphing utility buttons (Queue, Timer, Lyrics, [Comments], Shuffle, Repeat)
 * - Right: strictly circular (42.dp CircleShape) 3-dot More button that never gets squished
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveBottomToolbar(
    sleepTimerEnabled: Boolean,
    sleepTimerText: String?,
    showInlineLyrics: Boolean,
    showCommentButton: Boolean,
    showCommentSheet: Boolean,
    shuffleModeEnabled: Boolean,
    repeatMode: Int,
    isListenTogetherGuest: Boolean,
    isLandscape: Boolean,
    activeContainerColor: Color,
    activeContentColor: Color,
    inactiveContainerColor: Color,
    inactiveContentColor: Color,
    onOpenQueue: () -> Unit,
    onToggleSleepTimer: () -> Unit,
    onToggleLyrics: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val moreInteraction = remember { MutableInteractionSource() }
    val isMorePressed by moreInteraction.collectIsPressedAsState()
    val moreScale = animateFloatAsState(
        targetValue = if (isMorePressed) 0.90f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "moreButtonScale",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isLandscape) 24.dp else 20.dp,
                vertical = if (isLandscape) 8.dp else 10.dp,
            )
            .windowInsetsPadding(
                WindowInsets.systemBars.only(
                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                ),
            ),
    ) {
        // Left connected expressive toolbar group
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpressiveToolbarSegmentButton(
                icon = R.drawable.queue_music,
                contentDescription = stringResource(R.string.queue),
                isActive = false,
                enabled = true,
                position = ExpressiveToolbarPosition.LEADING,
                activeContainerColor = activeContainerColor,
                activeContentColor = activeContentColor,
                inactiveContainerColor = inactiveContainerColor,
                inactiveContentColor = inactiveContentColor,
                onClick = onOpenQueue,
                modifier = Modifier.testTag("expressive_toolbar_queue"),
            )

            ExpressiveToolbarSegmentButton(
                icon = R.drawable.timer,
                contentDescription = stringResource(R.string.sleep_timer),
                isActive = sleepTimerEnabled,
                enabled = !isListenTogetherGuest,
                position = ExpressiveToolbarPosition.MIDDLE,
                text = if (sleepTimerEnabled) sleepTimerText else null,
                activeContainerColor = activeContainerColor,
                activeContentColor = activeContentColor,
                inactiveContainerColor = inactiveContainerColor,
                inactiveContentColor = inactiveContentColor,
                onClick = onToggleSleepTimer,
                modifier = Modifier.testTag("expressive_toolbar_timer"),
            )

            ExpressiveToolbarSegmentButton(
                icon = R.drawable.lyrics,
                contentDescription = stringResource(R.string.lyrics),
                isActive = showInlineLyrics,
                enabled = true,
                position = ExpressiveToolbarPosition.MIDDLE,
                activeContainerColor = activeContainerColor,
                activeContentColor = activeContentColor,
                inactiveContainerColor = inactiveContainerColor,
                inactiveContentColor = inactiveContentColor,
                onClick = onToggleLyrics,
                modifier = Modifier.testTag("expressive_toolbar_lyrics"),
            )

            if (showCommentButton) {
                ExpressiveToolbarSegmentButton(
                    icon = R.drawable.chat_msg,
                    contentDescription = stringResource(R.string.player_comments),
                    isActive = showCommentSheet,
                    enabled = true,
                    position = ExpressiveToolbarPosition.MIDDLE,
                    activeContainerColor = activeContainerColor,
                    activeContentColor = activeContentColor,
                    inactiveContainerColor = inactiveContainerColor,
                    inactiveContentColor = inactiveContentColor,
                    onClick = onOpenComments,
                    modifier = Modifier.testTag("expressive_toolbar_comments"),
                )
            }

            ExpressiveToolbarSegmentButton(
                icon = R.drawable.shuffle,
                contentDescription = stringResource(R.string.shuffle),
                isActive = shuffleModeEnabled,
                enabled = !isListenTogetherGuest,
                position = ExpressiveToolbarPosition.MIDDLE,
                activeContainerColor = activeContainerColor,
                activeContentColor = activeContentColor,
                inactiveContainerColor = inactiveContainerColor,
                inactiveContentColor = inactiveContentColor,
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("expressive_toolbar_shuffle"),
            )

            ExpressiveToolbarSegmentButton(
                icon = when (repeatMode) {
                    Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                    else -> R.drawable.repeat
                },
                contentDescription = stringResource(R.string.repeat),
                isActive = repeatMode != Player.REPEAT_MODE_OFF,
                enabled = !isListenTogetherGuest,
                position = ExpressiveToolbarPosition.TRAILING,
                activeContainerColor = activeContainerColor,
                activeContentColor = activeContentColor,
                inactiveContainerColor = inactiveContainerColor,
                inactiveContentColor = inactiveContentColor,
                onClick = onToggleRepeat,
                modifier = Modifier.testTag("expressive_toolbar_repeat"),
            )
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))

        // Right-anchored 3-dot More button: guaranteed 100% circular
        Surface(
            onClick = onOpenMoreMenu,
            interactionSource = moreInteraction,
            shape = CircleShape,
            color = activeContainerColor,
            contentColor = activeContentColor,
            modifier = Modifier
                .size(42.dp)
                .graphicsLayer {
                    scaleX = moreScale.value
                    scaleY = moreScale.value
                }
                .testTag("expressive_toolbar_more"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.more_vert),
                    contentDescription = stringResource(R.string.player_more_options),
                    tint = activeContentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveToolbarSegmentButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    isActive: Boolean,
    enabled: Boolean,
    position: ExpressiveToolbarPosition,
    activeContainerColor: Color,
    activeContentColor: Color,
    inactiveContainerColor: Color,
    inactiveContentColor: Color,
    onClick: () -> Unit,
    text: String? = null,
    modifier: Modifier = Modifier,
) {
    val buttonHeight = 38.dp
    val fullCorner = buttonHeight / 2
    val innerCorner by animateDpAsState(
        targetValue = if (isActive) fullCorner else 6.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "toolbarInnerCorner",
    )
    val startCorner = if (position == ExpressiveToolbarPosition.LEADING) fullCorner else innerCorner
    val endCorner = if (position == ExpressiveToolbarPosition.TRAILING) fullCorner else innerCorner

    val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val containerColor by animateColorAsState(
        targetValue = if (isActive) activeContainerColor else inactiveContainerColor,
        animationSpec = colorSpec,
        label = "toolbarBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isActive) activeContentColor else inactiveContentColor,
        animationSpec = colorSpec,
        label = "toolbarFg",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "toolbarScale",
    )
    val contentAlpha = animateFloatAsState(
        targetValue = if (enabled) 1f else 0.38f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "toolbarAlpha",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(
            topStart = startCorner,
            bottomStart = startCorner,
            topEnd = endCorner,
            bottomEnd = endCorner,
        ),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .height(buttonHeight)
            .widthIn(min = buttonHeight)
            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                alpha = contentAlpha.value
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (text != null) 8.dp else 0.dp),
        ) {
            if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            } else {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
